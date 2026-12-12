import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;

/** Collect only actual outcomes from one test-run directory. Java 21; no external libraries. */
public class CollectResults {
    record Link(String id, String cls, String method, String level) {}
    record Result(String status, String actual, String evidence) {}
    static final String NS="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    static final Set<String> STATES=Set.of("PASS","FAIL","NOT RUN");
    static final Map<String,Link> links=new LinkedHashMap<>();
    static final Map<String,Result> outcomes=new LinkedHashMap<>();
    static final Pattern INDEX=Pattern.compile("^check(?:\\([^)]*\\))?\\[(\\d+)]$");
    static final Pattern ID=Pattern.compile("(?:UT|MVC|SVC|UI|MAN)-\\d{3}");
    static final Result NOT_RUN=new Result("NOT RUN","Chưa thực thi trong đợt này","");
    static Path run;
    static String safe(String s) {return s==null?"":s.replaceAll("[\\r\\n\\t]+"," ").strip();}
    static List<String[]> rows(Path path) throws IOException {
        if(!Files.isRegularFile(path))return List.of();
        try(var stream=Files.lines(path,StandardCharsets.UTF_8)) {
            return stream.skip(1).filter(s->!s.isBlank()).map(s->s.split("\t",-1)).toList();
        }
    }
    static String relative(Path path){return run.relativize(path).toString().replace('\\','/');}
    static boolean has(Element e,String tag){return e.getElementsByTagName(tag).getLength()>0;}
    static Document parse(InputStream in) throws Exception {
        var f=DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
        return f.newDocumentBuilder().parse(in);
    }
    static Document parse(Path path) throws Exception {try(var in=Files.newInputStream(path)){return parse(in);}}
    static void set(String id,Result r) {
        if(!links.containsKey(id)||!STATES.contains(r.status()))return;
        // A skipped later attempt must not erase a real earlier result in the same run.
        if(r.status().equals("NOT RUN") && !outcomes.getOrDefault(id,NOT_RUN).status().equals("NOT RUN"))return;
        outcomes.put(id,r);
    }
    static void readRuleChecks(Path p)throws IOException {
        for(var r:rows(p))if(r.length>=4&&r[0].startsWith("UT-"))set(r[0],new Result(r[3],safe(r[2]),relative(p)));
    }
    static String simple(String cls){return cls.substring(cls.lastIndexOf('.')+1);}
    static String findId(Element e, String prefix) {
        String cls = simple(e.getAttribute("classname"));
        String name = e.getAttribute("name").strip();

        var matcher = ID.matcher(name);

        while (matcher.find()) {
            String id = matcher.group();
            Link link = links.get(id);

            if (link != null
                    && link.cls().equals(cls)
                    && id.startsWith(prefix)) {
                return id;
            }
        }

        if (prefix.equals("UT-")
                && cls.equals("AsmBusinessRulesTest")) {

            var m = INDEX.matcher(name);

            if (m.matches()) {
                String id = String.format(
                        "UT-%03d",
                        Integer.parseInt(m.group(1))
                );

                return links.containsKey(id) ? id : null;
            }

            return null;
        }

        for (var link : links.values()) {
            if (link.id().startsWith(prefix)
                    && link.cls().equals(cls)
                    && (name.equals(link.method())
                    || name.equals(link.method() + "()"))) {
                return link.id();
            }
        }

        return null;
    }
    static int[] readXml(Path dir,boolean ui)throws Exception {
        int[] counts=new int[3];if(!Files.isDirectory(dir))return counts;
        try(var files=Files.list(dir)){
            for(Path f:files.filter(p->p.getFileName().toString().startsWith("TEST-")&&p.getFileName().toString().endsWith(".xml")).sorted().toList()){
                Document d=parse(f);NodeList tests=d.getElementsByTagName("testcase");
                for(int i=0;i<tests.getLength();i++){
                    Element e=(Element)tests.item(i);String status=has(e,"skipped")?"NOT RUN":has(e,"failure")||has(e,"error")?"FAIL":"PASS";
                    counts[status.equals("PASS")?0:status.equals("FAIL")?1:2]++;
                    String id=null;
                    for(String prefix:ui?List.of("UI-"):List.of("UT-","MVC-","SVC-"))if((id=findId(e,prefix))!=null)break;
                    if(id!=null)set(id,new Result(status,status.equals("PASS")?(ui?"Selenium assertions passed":"JUnit assertions passed"):
                            status.equals("FAIL")?"Test failed; see XML report":"Skipped; see test report",relative(f)));
                }
            }
        }
        return counts;
    }
    static void readUi(Path p)throws IOException {
        for(var r:rows(p))if(r.length>=4 && r[0].startsWith("UI-")){
            Link l=links.get(r[0]);if(l!=null&&l.method().equals(r[1]))set(r[0],new Result(r[2],safe(r[3]),relative(p)));
        }
    }
    static void readManual(Path p)throws IOException {
        for(var r:rows(p))if(r.length>=4&&r[0].startsWith("MAN-")){
            if(!STATES.contains(r[1]))throw new IllegalArgumentException("Invalid manual status: "+r[0]);
            if(!r[1].equals("NOT RUN")&&(r[2].isBlank()||r[3].isBlank()))throw new IllegalArgumentException("Manual case needs Actual and Evidence: "+r[0]);
            set(r[0],new Result(r[1],safe(r[2]),safe(r[3])));
        }
    }
    static long count(String status){return links.keySet().stream().filter(id->outcomes.getOrDefault(id,NOT_RUN).status().equals(status)).count();}
    static String totals(int[] c){return c[0]+" PASS / "+c[1]+" FAIL / "+c[2]+" SKIP";}
    static Element cell(Document doc,String ref){
        NodeList list=doc.getElementsByTagNameNS(NS,"c");for(int i=0;i<list.getLength();i++){Element e=(Element)list.item(i);if(e.getAttribute("r").equals(ref))return e;}
        throw new IllegalArgumentException("Workbook template missing cell "+ref);
    }
    static void textCell(Element e,String value){
        while(e.hasChildNodes())e.removeChild(e.getFirstChild());e.setAttribute("t","inlineStr");
        Document d=e.getOwnerDocument();Element is=d.createElementNS(NS,"is"),t=d.createElementNS(NS,"t");t.setTextContent(value);is.appendChild(t);e.appendChild(is);
    }
    static void cache(Document d,String ref,double val){
        Element e=cell(d,ref);NodeList v=e.getElementsByTagNameNS(NS,"v");
        Element n=v.getLength()>0?(Element)v.item(0):d.createElementNS(NS,"v");n.setTextContent(Double.toString(val));if(v.getLength()==0)e.appendChild(n);
    }
    static byte[] xml(Document d)throws Exception {
        TransformerFactory tf=TransformerFactory.newInstance();tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET,"");
        Transformer t=tf.newTransformer();t.setOutputProperty(OutputKeys.ENCODING,"UTF-8");t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION,"yes");
        var buf=new ByteArrayOutputStream();t.transform(new DOMSource(d),new StreamResult(buf));return buf.toByteArray();
    }
    static void workbook(Path template,Path output)throws Exception {
        // Validate the exact, supplied workbook schema; don't write to an arbitrary spreadsheet.
        if(template.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize()))throw new IllegalArgumentException("Do not overwrite template");
        Path tmp=output.resolveSibling(output.getFileName()+".tmp");
        try(ZipFile zip=new ZipFile(template.toFile())){
            Document cases, dash;
            try(var in=zip.getInputStream(zip.getEntry("xl/worksheets/sheet2.xml"))){cases=parse(in);}
            try(var in=zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))){dash=parse(in);}
            NodeList rr=cases.getElementsByTagNameNS(NS,"row");Set<String> seen=new HashSet<>();
            for(int i=0;i<rr.getLength();i++){
                Element row=(Element)rr.item(i);int rn=Integer.parseInt(row.getAttribute("r"));if(rn<5)continue;
                Element a=null,j=null,k=null;NodeList cs=row.getElementsByTagNameNS(NS,"c");
                for(int n=0;n<cs.getLength();n++){Element c=(Element)cs.item(n);String ref=c.getAttribute("r");if(ref.equals("A"+rn))a=c;else if(ref.equals("J"+rn))j=c;else if(ref.equals("K"+rn))k=c;}
                if(a==null||j==null||k==null)throw new IllegalArgumentException("Invalid test-case row "+rn);
                String id=a.getTextContent();if(!links.containsKey(id)||!seen.add(id))throw new IllegalArgumentException("Unexpected ID "+id);
                Result r=outcomes.getOrDefault(id,NOT_RUN);
                textCell(j,r.actual());textCell(k,r.status());
                String style=r.status().equals("PASS")?"8":r.status().equals("NOT RUN")?"9":"6";j.setAttribute("s",style);k.setAttribute("s",style);
                // Keep row dimensions and other cell styles; let existing status conditional formatting apply.
            }
            if(seen.size()!=links.size())throw new IllegalArgumentException("Test-case workbook and mapping differ");
            long pass=count("PASS"),fail=count("FAIL"),not=count("NOT RUN");
            cache(dash,"B5",links.size());cache(dash,"B6",pass);cache(dash,"B7",fail);cache(dash,"B8",not);
            cache(dash,"B9",(double)(pass+fail)/links.size());cache(dash,"B10",pass+fail==0?0:(double)pass/(pass+fail));
            textCell(cell(dash,"C6"),"Kết quả có minh chứng trong đợt chạy này.");
            try(var z=new ZipOutputStream(Files.newOutputStream(tmp))){
                for(var entries=zip.entries();entries.hasMoreElements();){var ent=entries.nextElement();z.putNextEntry(new ZipEntry(ent.getName()));
                    if(ent.getName().equals("xl/worksheets/sheet1.xml"))z.write(xml(dash));
                    else if(ent.getName().equals("xl/worksheets/sheet2.xml"))z.write(xml(cases));
                    else try(var in=zip.getInputStream(ent)){in.transferTo(z);}z.closeEntry();
                }
            }
        } catch(Exception e){Files.deleteIfExists(tmp);throw e;}
        Files.move(tmp,output,StandardCopyOption.REPLACE_EXISTING);
    }
    static void loadMap(Path path)throws IOException {
        for(var r:rows(path))if(r.length==4){if(!ID.matcher(r[0]).matches()||links.put(r[0],new Link(r[0],r[1],r[2],r[3]))!=null)throw new IllegalArgumentException("Bad test map: "+r[0]);}
        if(links.size()!=328)throw new IllegalArgumentException("Expected 328 unique cases");
    }
    static void verifyUi(Path path,String suite)throws IOException {
        Set<String> expected=new TreeSet<>();
        if(suite.equals("smoke"))expected.addAll(List.of("UI-001","UI-002","UI-003","UI-011","UI-015"));
        else if(suite.equals("full"))for(String id:links.keySet()){if(id.startsWith("UI-"))expected.add(id);}
        else throw new IllegalArgumentException("Expected smoke/full");
        Set<String> seen=new HashSet<>();
        for(var r:rows(path)){
            if(r.length<4||!expected.contains(r[0])||!seen.add(r[0])||!links.get(r[0]).method().equals(r[1])||!r[2].equals("PASS"))
                throw new IllegalStateException("UI did not pass exactly the required cases: "+Arrays.toString(r));
        }
        if(!seen.equals(expected))throw new IllegalStateException("UI report incomplete: "+seen.size()+" / "+expected.size());
        System.out.println("Verified all "+expected.size()+" "+suite+" UI cases passed.");
    }
    static void verifyJUnit(Path dir)throws Exception {
        run=dir.toAbsolutePath().normalize().getParent();
        int[] counts=readXml(dir.toAbsolutePath().normalize(),false);
        long mapped=links.keySet().stream().filter(id->id.startsWith("UT-")||id.startsWith("MVC-")||id.startsWith("SVC-")).filter(id->outcomes.getOrDefault(id,NOT_RUN).status().equals("PASS")).count();
        if(counts[1]!=0||counts[2]!=0||mapped!=86)throw new IllegalStateException("JUnit incomplete or failing: "+totals(counts)+"; mapped PASS "+mapped+"/86");
        for(String cls:List.of("DemoLoginSqlIntegrationTest","AiDocumentSqlTest","AsmnhomApplicationTests","AssistantKnowledgeSmokeTest")){
            try(var files=Files.list(dir)){if(files.noneMatch(p->p.getFileName().toString().endsWith("."+cls+".xml")))throw new IllegalStateException("Missing integration test report: "+cls);}
        }
        System.out.println("Verified all 86 mapped JUnit cases and SQL integration reports; "+totals(counts));
    }
    public static void main(String[] args)throws Exception {
        if(args.length==4&&args[0].equals("--verify-ui")){loadMap(Path.of(args[2]));verifyUi(Path.of(args[1]),args[3]);return;}
        if(args.length==3&&args[0].equals("--verify-junit")){loadMap(Path.of(args[2]));verifyJUnit(Path.of(args[1]));return;}
        if(args.length<2||args.length>3)throw new IllegalArgumentException("CollectResults <run-dir> <test-case-map.tsv> [Test_Case.xlsx]");
        run=Path.of(args[0]).toAbsolutePath().normalize();Files.createDirectories(run);loadMap(Path.of(args[1]));
        readRuleChecks(run.resolve("rulechecks/results.tsv"));
        int[] junit=readXml(run.resolve("junit"),false),smoke=readXml(run.resolve("smoke/reports"),true);
        readUi(run.resolve("smoke/ui-results.tsv"));
        int[] full=readXml(run.resolve("testng/reports"),true);readUi(run.resolve("testng/ui-results.tsv"));
        readManual(run.resolve("manual-results.tsv"));
        List<String> out=new ArrayList<>();out.add("ID\tStatus\tActual\tEvidence");
        for(String id:links.keySet()){Result r=outcomes.getOrDefault(id,NOT_RUN);out.add(String.join("\t",id,r.status(),safe(r.actual()),safe(r.evidence())));}
        Files.write(run.resolve("combined-results.tsv"),out,StandardCharsets.UTF_8);
        StringBuilder md=new StringBuilder("# TEST EXECUTION REPORT — CareerPathBooking\n\nKết quả theo đúng mã Test Case trong đợt này.\n\n| Nhóm | Tổng | PASS | FAIL | NOT RUN |\n|---|---:|---:|---:|---:|\n");
        for(String prefix:List.of("UT-","MVC-","SVC-","UI-","MAN-")){
            var ids=links.keySet().stream().filter(x->x.startsWith(prefix)).toList();long p=ids.stream().filter(x->outcomes.getOrDefault(x,NOT_RUN).status().equals("PASS")).count(),f=ids.stream().filter(x->outcomes.getOrDefault(x,NOT_RUN).status().equals("FAIL")).count();
            md.append("| ").append(prefix).append(" | ").append(ids.size()).append(" | ").append(p).append(" | ").append(f).append(" | ").append(ids.size()-p-f).append(" |\n");
        }
        md.append("| **Tổng** | ").append(links.size()).append(" | ").append(count("PASS")).append(" | ").append(count("FAIL")).append(" | ").append(count("NOT RUN")).append(" |\n\n## Báo cáo tự động (bao gồm regression ngoài ma trận)\n\n- JUnit XML: ").append(totals(junit)).append("\n- Smoke XML: ").append(totals(smoke)).append("\n- Full TestNG XML: ").append(totals(full)).append("\n\nKhông có XML không đồng nghĩa bộ test đạt. Smoke và Full có các ID trùng nhau; ma trận không đếm hai lần.\n\n## Trạng thái giai đoạn\n\n");
        for(var r:rows(run.resolve("phase-status.tsv")))if(r.length>=3)md.append("- ").append(r[0]).append(": ").append(r[1]).append(" — ").append(safe(r[2])).append("\n");
        md.append("\nChi tiết: combined-results.tsv; báo cáo XML, ảnh và log trong thư mục đợt chạy.\n");
        Files.writeString(run.resolve("Test_Execution_Report.md"),md,StandardCharsets.UTF_8);
        if(args.length==3&&Files.isRegularFile(Path.of(args[2])))workbook(Path.of(args[2]),run.resolve("Test_Case_KetQua.xlsx"));
        System.out.printf("Mapped cases: %d PASS, %d FAIL, %d NOT RUN / %d%n",count("PASS"),count("FAIL"),count("NOT RUN"),links.size());
    }
}

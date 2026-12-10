package poly.edu.careerpath.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.DataFormatter;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

@Service
public class AiDocumentService {
    private final RagService rag;
    public AiDocumentService(RagService rag){this.rag=rag;}
    @Transactional(rollbackFor=Exception.class)
    public int ingest(MultipartFile file)throws IOException{
        if(file.isEmpty()||file.getSize()>5*1024*1024)throw new IllegalArgumentException("Tài liệu phải từ 1 byte đến 5 MB.");
        String name=Objects.toString(file.getOriginalFilename(),"document").replaceAll("[^\\p{L}\\p{N} ._-]","_");
        if(name.length()>150)name=name.substring(name.length()-150);
        int dot = name.lastIndexOf('.');
        String ext = dot > 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        String text;
        switch(ext){
            case "pdf" -> {try(var pdf=Loader.loadPDF(file.getBytes())){if(pdf.getNumberOfPages()>150)throw new IllegalArgumentException("Tối đa 150 trang.");text=new PDFTextStripper().getText(pdf);}}
            case "docx" -> {try(var doc=new XWPFDocument(file.getInputStream())){StringBuilder b=new StringBuilder();doc.getParagraphs().forEach(p->b.append(p.getText()).append('\n'));doc.getTables().forEach(t->t.getRows().forEach(r->{r.getTableCells().forEach(c->b.append(c.getText()).append(" | "));b.append('\n');}));text=b.toString();}}
            case "xlsx" -> {try(var book=new XSSFWorkbook(file.getInputStream())){StringBuilder b=new StringBuilder();var fmt=new DataFormatter();for(var sheet:book){for(var row:sheet){for(var cell:row)b.append(fmt.formatCellValue(cell)).append(" | ");b.append('\n');if(b.length()>250000)throw new IllegalArgumentException("Tài liệu quá dài.");}}text=b.toString();}}
            case "txt", "csv" -> {
                text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file.getBytes())).toString();
                if (text.startsWith("\uFEFF")) text = text.substring(1);
            }
            default -> throw new IllegalArgumentException("Chỉ nhận PDF, DOCX, XLSX, TXT, CSV.");
        }
        if (text.codePoints().anyMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t')) {
            throw new IllegalArgumentException("Tài liệu chứa dữ liệu không phải văn bản.");
        }
        text = Normalizer.normalize(text, Normalizer.Form.NFC).replace("\r\n", "\n").strip();if(text.isBlank()||text.length()>250000)throw new IllegalArgumentException("Không có văn bản đọc được hoặc quá 250.000 ký tự. PDF ảnh cần OCR bên ngoài.");
        rag.lockDocumentImport();
        int count=0;Set<String> existing=new HashSet<>();for(var k:rag.all())existing.add(k.content());
        for(int start=0;start<text.length();){int end=Math.min(text.length(),start+1800);if(end<text.length()){int cut=text.lastIndexOf('\n',end);if(cut>start+900)end=cut;}if (Character.isHighSurrogate(text.charAt(end-1))) end--;String chunk=text.substring(start,end).strip();if(!chunk.isBlank()&&existing.add(chunk)){rag.save(null,name+" #"+(start+1),chunk,"Tài liệu Admin","Tài liệu tải lên: "+name);count++;}start=end;}
        return count;
    }
}

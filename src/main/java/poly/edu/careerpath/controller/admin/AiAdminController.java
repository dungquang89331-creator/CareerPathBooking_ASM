package poly.edu.careerpath.controller.admin;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.careerpath.service.*;

@Controller
@RequestMapping("/admin/ai")
public class AiAdminController {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(AiAdminController.class);
    private final RagService rag;private final AiDocumentService docs;private final GeminiService gemini;
    public AiAdminController(RagService rag,AiDocumentService docs,GeminiService gemini){this.rag=rag;this.docs=docs;this.gemini=gemini;}
    @GetMapping public String page(@RequestParam(defaultValue="") String q,@RequestParam(required=false) Long edit,Model m){var all=rag.all();m.addAttribute("items",q.isBlank()?all:all.stream().filter(k->RagService.score(q,k.title(),k.content())>0).toList());m.addAttribute("edit",all.stream().filter(k->edit!=null&&k.id()==edit).findFirst().orElse(null));m.addAttribute("configured",gemini.configured());m.addAttribute("q",q);return "admin/ai";}
    @PostMapping("/save") public String save(@RequestParam(required=false) Long id,@RequestParam String title,@RequestParam String content,@RequestParam String category,@RequestParam String source,RedirectAttributes a){try{rag.save(id,title,content,category,source);a.addFlashAttribute("success","Đã lưu kiến thức.");}catch(IllegalArgumentException e){a.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/ai";}
    @PostMapping("/disable") public String disable(@RequestParam long id,RedirectAttributes a){rag.disable(id);a.addFlashAttribute("success","Đã vô hiệu hóa kiến thức.");return "redirect:/admin/ai";}
    @PostMapping("/upload")
    public String upload(@RequestParam MultipartFile file, RedirectAttributes flash) {
        try {
            int count = docs.ingest(file);
            flash.addFlashAttribute("success", count == 0 ? "Tài liệu không có đoạn kiến thức mới."
                    : "Đã thêm " + count + " đoạn kiến thức.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        } catch (java.io.IOException | org.apache.poi.ooxml.POIXMLException ex) {
            LOG.info("Knowledge import rejected ({})", ex.getClass().getSimpleName());
            flash.addFlashAttribute("error", "Không đọc được tài liệu. Kiểm tra định dạng, mã hóa UTF-8 và mật khẩu tệp.");
        }
        return "redirect:/admin/ai";
    }
    @PostMapping("/test") public String test(RedirectAttributes a){boolean ok=gemini.generate("Trả lời ngắn: CareerPath hỗ trợ hướng nghiệp.").isPresent();a.addFlashAttribute(ok?"success":"error",ok?"Gemini đã phản hồi.":"Gemini chưa phản hồi: kiểm tra key, model, mạng và hạn mức.");return "redirect:/admin/ai";}
}

package poly.edu.careerpath.controller.admin;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.careerpath.repository.*;import poly.edu.careerpath.dto.*;import poly.edu.careerpath.service.*;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.exception.BusinessException;
@Controller @RequiredArgsConstructor @RequestMapping("/admin/category") public class CategoryAdminController {
    private final ConsultationCategoryRepository repo;private final AdminService service;
    @GetMapping({"","/index"}) public String index(Model m){m.addAttribute("categories",repo.findAllByOrderByNameAsc());return "admin/categories";}
    @GetMapping("/create") public String create(Model m){m.addAttribute("form",new CategoryForm());m.addAttribute("editing",false);return "admin/category-form";}
    @GetMapping("/edit/{id}") public String edit(@PathVariable String id,Model m){ConsultationCategory c=repo.findById(id).orElseThrow();CategoryForm f=new CategoryForm();f.setId(c.getId());f.setName(c.getName());m.addAttribute("form",f);m.addAttribute("editing",true);return "admin/category-form";}
    @PostMapping("/save") public String save(@Valid @ModelAttribute("form") CategoryForm f,BindingResult br,Model m,RedirectAttributes ra){if(br.hasErrors()){m.addAttribute("editing",f.getId()!=null && !f.getId().isBlank() && repo.existsById(f.getId()));return "admin/category-form";}service.saveCategory(f);ra.addFlashAttribute("success","Đã lưu danh mục.");return "redirect:/admin/category/index";}
    @PostMapping("/delete/{id}") public String delete(@PathVariable String id,RedirectAttributes ra){try{service.deleteCategory(id);ra.addFlashAttribute("success","Đã xóa danh mục.");}catch(BusinessException e){ra.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/category/index";}
}

package poly.edu.careerpath.controller.admin;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;import org.springframework.web.servlet.mvc.support.RedirectAttributes;import org.springframework.web.multipart.MultipartFile;
import poly.edu.careerpath.repository.*;import poly.edu.careerpath.dto.*;import poly.edu.careerpath.service.*;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.exception.BusinessException;
import org.springframework.data.domain.*;
@Controller @RequiredArgsConstructor @RequestMapping("/admin/package") public class PackageAdminController {
    private final ConsultationPackageRepository repo;private final ConsultationCategoryRepository categories;private final AdminService service;private final UploadService files;
    @GetMapping({"","/index","/page"}) public String index(@RequestParam(defaultValue="0") int page,Model m){m.addAttribute("packages",repo.findAll(PageRequest.of(Math.max(0,page),8,Sort.by("id").descending())));return "admin/packages";}
    @GetMapping("/create") public String create(Model m){m.addAttribute("form",new PackageForm());m.addAttribute("categories",categories.findAllByOrderByNameAsc());return "admin/package-form";}
    @GetMapping("/edit/{id}") public String edit(@PathVariable int id,Model m){ConsultationPackage p=repo.findById(id).orElseThrow();PackageForm f=new PackageForm();f.setId(p.getId());f.setName(p.getName());f.setPrice(p.getPrice());f.setDuration(p.getDuration());f.setDescription(p.getDescription());f.setImage(p.getImage());f.setActive(p.getActive());f.setCategoryId(p.getCategory().getId());m.addAttribute("form",f);m.addAttribute("categories",categories.findAllByOrderByNameAsc());return "admin/package-form";}
    @PostMapping("/save") public String save(@Valid @ModelAttribute("form") PackageForm f,BindingResult br,@RequestParam(value="file",required=false) MultipartFile file,Model m,RedirectAttributes ra){
        if(br.hasErrors()){m.addAttribute("categories",categories.findAllByOrderByNameAsc());return "admin/package-form";}
        try{String path=files.saveImage(file);service.savePackage(f,path);ra.addFlashAttribute("success","Đã lưu gói tư vấn.");return "redirect:/admin/package/index";}
        catch(BusinessException e){m.addAttribute("error",e.getMessage());m.addAttribute("categories",categories.findAllByOrderByNameAsc());return "admin/package-form";}
    }
    @PostMapping("/delete/{id}") public String delete(@PathVariable int id,RedirectAttributes ra){try{service.removePackage(id);ra.addFlashAttribute("success","Đã xóa hoặc ngừng kích hoạt gói có lịch liên quan.");}catch(BusinessException e){ra.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/package/index";}
}

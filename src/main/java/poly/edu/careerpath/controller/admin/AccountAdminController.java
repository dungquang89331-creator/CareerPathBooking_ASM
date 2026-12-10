package poly.edu.careerpath.controller.admin;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;import jakarta.servlet.http.HttpSession;import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.careerpath.repository.*;import poly.edu.careerpath.dto.*;import poly.edu.careerpath.service.*;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.exception.BusinessException;
import java.util.*;
@Controller @RequiredArgsConstructor @RequestMapping("/admin/account") public class AccountAdminController {
    private final AccountRepository repo;private final ConsultantRepository consultants;private final ConsultantAccountRepository relations;private final AdminService service;
    @GetMapping({"","/index"}) public String index(@RequestParam(required=false) String keyword,@RequestParam(required=false) String role,Model m){java.util.List<Account> rows=keyword==null||keyword.isBlank()?repo.findAll():repo.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(keyword,keyword);
        if(role!=null&&!role.isBlank())rows=rows.stream().filter(a->role.equals(a.getRole())).toList();
        m.addAttribute("accounts",rows);m.addAttribute("keyword",keyword);m.addAttribute("role",role);return "admin/accounts";}
    @GetMapping("/create") public String create(Model m){m.addAttribute("form",new AccountAdminForm());m.addAttribute("editing",false);m.addAttribute("consultants",consultants.findAll());return "admin/account-form";}
    @GetMapping("/edit/{id}") public String edit(@PathVariable String id,Model m){Account a=repo.findById(id).orElseThrow();if(a.isRootAdmin())return "redirect:/admin/account/index";AccountAdminForm f=new AccountAdminForm();f.setUsername(a.getUsername());f.setFullname(a.getFullname());f.setEmail(a.getEmail());f.setRole(a.getRole());f.setActive(a.getActive());relations.findById(id).ifPresent(c->f.setConsultantId(c.getConsultant().getId()));m.addAttribute("form",f);m.addAttribute("editing",true);m.addAttribute("consultants",consultants.findAll());return "admin/account-form";}
    @PostMapping("/save") public String save(@Valid @ModelAttribute("form") AccountAdminForm f,BindingResult br,Model m,RedirectAttributes ra){m.addAttribute("editing",f.getUsername()!=null&&repo.existsById(f.getUsername()));if(br.hasErrors()){m.addAttribute("consultants",consultants.findAll());return "admin/account-form";}try{service.saveAccount(f);ra.addFlashAttribute("success","Đã lưu tài khoản.");return "redirect:/admin/account/index";}catch(BusinessException ex){m.addAttribute("error",ex.getMessage());m.addAttribute("consultants",consultants.findAll());return "admin/account-form";}}
    @PostMapping("/delete/{id}") public String delete(@PathVariable String id,HttpSession s,RedirectAttributes ra){
        try{service.removeAccount(id,s.getAttribute("CURRENT_USER").toString());ra.addFlashAttribute("success","Đã xóa tài khoản không có dữ liệu liên quan hoặc khóa tài khoản có lịch sử.");}
        catch(BusinessException ex){ra.addFlashAttribute("error",ex.getMessage());}
        return "redirect:/admin/account/index";
    }
    @PostMapping("/disable/{id}") public String disable(@PathVariable String id,HttpSession s,RedirectAttributes ra){try{service.disableAccount(id,s.getAttribute("CURRENT_USER").toString());ra.addFlashAttribute("success","Đã khóa tài khoản.");}catch(BusinessException ex){ra.addFlashAttribute("error",ex.getMessage());}return "redirect:/admin/account/index";}
}

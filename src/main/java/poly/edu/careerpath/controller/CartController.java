package poly.edu.careerpath.controller;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.web.servlet.mvc.support.RedirectAttributes;import org.springframework.ui.Model;
import jakarta.servlet.http.HttpSession;import jakarta.validation.Valid;import org.springframework.validation.BindingResult;
import poly.edu.careerpath.service.*;import poly.edu.careerpath.dto.*;import poly.edu.careerpath.exception.BusinessException;
@Controller @RequiredArgsConstructor @RequestMapping("/cart") public class CartController {
    private final CartService cart;
    @org.springframework.beans.factory.annotation.Autowired private org.springframework.context.MessageSource messages;
    private String text(String key,String fallback){return messages.getMessage("repair."+key,null,fallback,org.springframework.context.i18n.LocaleContextHolder.getLocale());}
    private String error(BusinessException ex){return switch(ex.getMessage()) {
        case "Gói tư vấn này đã tồn tại trong giỏ hàng." -> text("cart.duplicate",ex.getMessage());
        case "Số buổi không hợp lệ." -> text("cart.invalid.quantity",ex.getMessage());
        case "Hiện chưa có chuyên viên phù hợp với gói tư vấn này." -> text("cart.no.expert",ex.getMessage());
        case "Giỏ tối đa 15 gói tư vấn." -> text("cart.max",ex.getMessage());
        default -> ex.getMessage();
    };}
    @GetMapping({"","/index"}) public String view(HttpSession s,Model m){var rows=cart.views(cart.items(s),(String)m.getAttribute("currentRole"));m.addAttribute("rows",rows);m.addAttribute("total",cart.total(rows));m.addAttribute("times",CartService.TIMES);return "cart/index";}
    @PostMapping("/add/{id}") public String add(@PathVariable int id,@RequestParam(defaultValue="1") int quantity,HttpSession s,RedirectAttributes r){try{cart.add(s,id,quantity);r.addFlashAttribute("success",text("cart.added","Đã thêm gói tư vấn vào giỏ."));}catch(BusinessException ex){r.addFlashAttribute("error",error(ex));}return "redirect:/cart/index";}
    @PostMapping("/update") public String update(@Valid @ModelAttribute CartLineForm form,BindingResult result,HttpSession s,RedirectAttributes r){
        if(result.hasErrors()){r.addFlashAttribute("error",result.getAllErrors().get(0).getDefaultMessage());return "redirect:/cart/index";}
        try{cart.update(s,form);r.addFlashAttribute("success",text("cart.updated","Đã cập nhật khung giờ."));}catch(BusinessException ex){r.addFlashAttribute("error",error(ex));}return "redirect:/cart/index";
    }
    @PostMapping("/remove/{id}") public String remove(@PathVariable String id,HttpSession s){cart.remove(s,id);return "redirect:/cart/index";}
    @PostMapping("/clear") public String clear(HttpSession s){cart.clear(s);return "redirect:/cart/index";}
}

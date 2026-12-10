package poly.edu.careerpath.controller;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;
import poly.edu.careerpath.service.*;import poly.edu.careerpath.entity.*;import org.springframework.data.domain.Page;
@Controller @RequiredArgsConstructor @RequestMapping("/consultation") public class ConsultationController {
    private final CatalogService catalog;
    @GetMapping("/offers") public String offers(Model m){if("CONSULTANT".equals(m.getAttribute("currentRole")))return "redirect:/consultation/list";m.addAttribute("offers",catalog.offerEligible());return "consultation/offers";}
    @GetMapping({"/list","/search","/search-price"})
    public String list(@RequestParam(required=false) String keyword,@RequestParam(required=false) String category,@RequestParam(required=false) Double min,
       @RequestParam(required=false) Double max,@RequestParam(defaultValue="newest") String sort,@RequestParam(defaultValue="0") int page,Model m){
        Page<ConsultationPackage> result=catalog.search(keyword,category,min,max,sort,page);
        m.addAttribute("packages",result);m.addAttribute("categories",catalog.categories());m.addAttribute("keyword",keyword);m.addAttribute("selectedCategory",category);
        m.addAttribute("minPrice",min);m.addAttribute("maxPrice",max);m.addAttribute("sort",sort);return "consultation/list";
    }
    @GetMapping("/category/{id}") public String category(@PathVariable String id){return "redirect:/consultation/list?category="+id;}
    @GetMapping("/detail/{id}") public String detail(@PathVariable int id,@RequestParam(required=false) String from,@RequestParam(required=false) String keyword,@RequestParam(required=false) String category,@RequestParam(required=false) Double min,@RequestParam(required=false) Double max,@RequestParam(defaultValue="newest") String sort,@RequestParam(defaultValue="0") int page,Model m){
        m.addAttribute("fromOffers","offers".equals(from));m.addAttribute("backKeyword",keyword);m.addAttribute("backCategory",category);m.addAttribute("backMin",min);m.addAttribute("backMax",max);m.addAttribute("backSort",sort);m.addAttribute("backPage",Math.max(0,page));ConsultationPackage p=catalog.get(id);m.addAttribute("pkg",p);m.addAttribute("experts",catalog.availableConsultants(id));m.addAttribute("related",catalog.related(p));return "consultation/detail";}
}

package poly.edu.careerpath.config;
import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;import jakarta.servlet.http.HttpSession;import poly.edu.careerpath.service.*;import poly.edu.careerpath.entity.*;
@ControllerAdvice @RequiredArgsConstructor public class GlobalModel {
    private final AuthService auth;private final CartService cart;
    @Value("${app.contact.email}") private String email;
    @Value("${app.contact.facebook}") private String facebook;
    @Value("${app.contact.zalo}") private String zalo;
    @Value("${app.contact.map}") private String map;
    @Value("${app.contact.map-embed:}") private String mapEmbed;
    @Value("${app.theme.default:default}") private String defaultTheme;
    @ModelAttribute public void shared(Model model,HttpSession session){
        model.addAttribute("combo",Combo.now());
        model.addAttribute("defaultTheme",defaultTheme);
        Account a=auth.current(session);
        model.addAttribute("currentAccount",a);model.addAttribute("currentRole",a==null?"GUEST":a.getRole());
        var cartItems=cart.items(session);model.addAttribute("cartCount",cartItems.size());model.addAttribute("cartPackageIds",cartItems.stream().map(i->i.getPackageId()).collect(java.util.stream.Collectors.toSet()));model.addAttribute("contactEmail",contactEmail(email));
        model.addAttribute("facebookUrl",contactUrl(facebook));model.addAttribute("zaloUrl",contactUrl(zalo));model.addAttribute("mapUrl",contactUrl(map));model.addAttribute("mapEmbed",contactUrl(mapEmbed));
    }
    static String contactEmail(String raw){
        String value=raw==null?"":raw.strip();
        if(!value.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || value.toLowerCase(java.util.Locale.ROOT).endsWith(".invalid") || value.toLowerCase(java.util.Locale.ROOT).endsWith(".demo"))return "";
        return value;
    }
    static String contactUrl(String raw){
        try{
            var uri=java.net.URI.create(raw==null?"":raw.strip());
            String host=uri.getHost(); String path=uri.getPath();
            if(!"https".equalsIgnoreCase(uri.getScheme()) || host==null || uri.getUserInfo()!=null || host.toLowerCase(java.util.Locale.ROOT).endsWith(".invalid"))return "";
            if((path==null||path.isBlank()||path.equals("/")) && uri.getQuery()==null)return "";
            return uri.toString();
        }catch(IllegalArgumentException ex){return "";}
    }
}

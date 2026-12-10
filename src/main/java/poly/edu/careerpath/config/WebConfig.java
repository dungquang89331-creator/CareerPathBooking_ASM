package poly.edu.careerpath.config;
import lombok.RequiredArgsConstructor;import org.springframework.context.annotation.Configuration;import org.springframework.beans.factory.annotation.Value;import org.springframework.web.servlet.config.annotation.*;
import poly.edu.careerpath.interceptor.*;import java.nio.file.Paths;
@Configuration @RequiredArgsConstructor public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor auth;private final LogInterceptor log;private final CsrfInterceptor csrf;
    @Value("${app.upload-dir:uploads}") private String upload;
    @Override public void addInterceptors(InterceptorRegistry registry){
        String[] excludes={"/css/**","/js/**","/images/**","/vendor/**","/fonts/**","/icons/**","/audio/**","/data/music-playlists.json","/uploads/**","/favicon.ico","/error"};
        registry.addInterceptor(log).addPathPatterns("/**").excludePathPatterns(excludes).order(1);
        registry.addInterceptor(auth).addPathPatterns("/**").excludePathPatterns(excludes).order(2);
        registry.addInterceptor(csrf).addPathPatterns("/**").excludePathPatterns(excludes).order(3);
    }
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry){registry.addResourceHandler("/uploads/**").addResourceLocations(Paths.get(upload).toAbsolutePath().normalize().toUri().toString()+"/");}
}

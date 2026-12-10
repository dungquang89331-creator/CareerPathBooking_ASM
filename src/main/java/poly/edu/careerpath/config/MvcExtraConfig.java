package poly.edu.careerpath.config;
import lombok.RequiredArgsConstructor;import org.springframework.context.annotation.Configuration;import org.springframework.web.servlet.config.annotation.*;
@Configuration @RequiredArgsConstructor public class MvcExtraConfig implements WebMvcConfigurer {
    private final LocaleConfig locale;
    @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(locale.localeChangeInterceptor()).addPathPatterns("/**");}
}

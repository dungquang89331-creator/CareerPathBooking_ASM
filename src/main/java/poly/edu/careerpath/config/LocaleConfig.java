package poly.edu.careerpath.config;
import org.springframework.context.annotation.*;import org.springframework.web.servlet.*;import org.springframework.web.servlet.i18n.*;import java.util.*;
@Configuration public class LocaleConfig {
    @Bean public LocaleResolver localeResolver(){SessionLocaleResolver r=new SessionLocaleResolver();r.setDefaultLocale(Locale.forLanguageTag("vi"));return r;}
    @Bean public LocaleChangeInterceptor localeChangeInterceptor(){LocaleChangeInterceptor i=new LocaleChangeInterceptor();i.setParamName("lang");return i;}
}

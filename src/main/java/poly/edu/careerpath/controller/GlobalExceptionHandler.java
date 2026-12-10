package poly.edu.careerpath.controller;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.HandlerMapping;
import poly.edu.careerpath.exception.BusinessException;
@ControllerAdvice public class GlobalExceptionHandler {
    private static final Logger LOG=LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @ExceptionHandler(BusinessException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String business(BusinessException e,Model model){model.addAttribute("error",e.getMessage());return "error/business";}
    @ExceptionHandler({MethodArgumentTypeMismatchException.class,MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String badRequest(Model model){model.addAttribute("error","Tham số không hợp lệ. Vui lòng kiểm tra dữ liệu và thử lại.");return "error/business";}
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String fileTooLarge(Model model) {
        model.addAttribute("error", "Tệp tải lên tối đa 5 MB. Vui lòng chọn tệp nhỏ hơn.");
        return "error/business";
    }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(){return "error/404";}
    @ExceptionHandler(Exception.class) @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String general(Exception e,Model model,HttpServletRequest req){
        // Log only routing context, not request bodies, query parameters or credentials.
        LOG.error("Unhandled request error: {} {} handler={}",req.getMethod(),req.getServletPath(),req.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE),e);
        model.addAttribute("error","Hệ thống gặp lỗi. Vui lòng kiểm tra log hoặc thử lại.");return "error/business";
    }
}

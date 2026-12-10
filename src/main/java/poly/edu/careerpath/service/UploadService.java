package poly.edu.careerpath.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory; import org.springframework.beans.factory.annotation.Value; import org.springframework.web.multipart.MultipartFile;
import poly.edu.careerpath.exception.BusinessException; import java.nio.file.*; import java.io.IOException; import java.util.*;
@Service public class UploadService {
    private static final Logger LOG = LoggerFactory.getLogger(UploadService.class);
    @Value("${app.upload-dir:uploads}") private String dir;
    public String saveImage(MultipartFile f){return save(f,true);}
    public String saveAttachment(MultipartFile f){return save(f,false);}
    private String save(MultipartFile f,boolean image){
        if(f==null||f.isEmpty())return null;
        if(f.getSize()>5*1024*1024)throw new BusinessException("Tệp tải lên tối đa 5 MB.");
        try{
            byte[] header=Arrays.copyOf(f.getBytes(),Math.min(16,(int)f.getSize()));
            boolean png=header.length>=8&&(header[0]&255)==137&&header[1]==80&&header[2]==78&&header[3]==71;
            boolean jpeg=header.length>=3&&(header[0]&255)==255&&(header[1]&255)==216&&(header[2]&255)==255;
            boolean webp=header.length>=12&&new String(header,0,4,java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")&&new String(header,8,4,java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP");
            boolean pdf=header.length>=5&&new String(header,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-");
            if(!(png||jpeg||webp||(!image&&pdf)))throw new BusinessException(image?"Chỉ hỗ trợ JPEG, PNG, WebP.":"Chỉ hỗ trợ PDF hoặc ảnh JPEG, PNG, WebP.");
            String ext=png?"png":jpeg?"jpg":webp?"webp":"pdf";String filename=UUID.randomUUID()+"."+ext;
            Path directory = Paths.get(image ? dir : "private-attachments").toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Path file = directory.resolve(filename);
            try (var input = f.getInputStream()) {
                Files.copy(input, file);
            } catch (IOException failure) {
                deleteIncomplete(file);
                throw failure;
            }
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) deleteIncomplete(file);
                    }
                });
            }
            return image?"/uploads/"+filename:"private-attachments/"+filename;
        } catch (IOException ex) {
            LOG.warn("Could not store upload ({})", ex.getClass().getSimpleName());
            throw new BusinessException("Không thể lưu tệp tải lên.");
        }
    }
    private void deleteIncomplete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            LOG.warn("Could not discard incomplete upload ({})", ex.getClass().getSimpleName());
        }
    }
}

package poly.edu.careerpath.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RagService {
    private final JdbcTemplate db;
    public RagService(JdbcTemplate db){this.db=db;}
    public record Knowledge(long id,String title,String content,String category,String source){}
    public static String normalize(String s){return Normalizer.normalize(s==null?"":s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replaceAll("(?<![0-9])\\.|\\.(?![0-9])"," ").replaceAll("[^\\p{L}\\p{N}.]+"," ").strip();}
    private static final Set<String> STOP=Set.of("toi","tui","ban","cho","hoi","cua","nhu","nao","nhung","mot","cac","hay","voi","gi","la","co","ve","nen","hoc","muon","can","lam","xin","duoc","khong","thi","the","nay","do","va","tu");
    public static Set<String> words(String s){return Arrays.stream(normalize(s).split(" +")).filter(x->x.length()>1&&!STOP.contains(x)).collect(Collectors.toCollection(LinkedHashSet::new));}
    public static int score(String query, String title, String content) {
        String normalized = normalize(query);
        return score(normalized, words(normalized), title, content);
    }

    private static int score(String query, Set<String> terms, String title, String content) {
        String normalizedTitle = normalize(title);
        var titleWords = new HashSet<>(List.of(normalizedTitle.split(" +")));
        var contentWords = new HashSet<>(List.of(normalize(content).split(" +")));
        int score = query.length() > 3 && normalizedTitle.contains(query) ? 15 : 0;
        for (String term : terms) {
            if (titleWords.contains(term)) score += 5;
            else if (contentWords.contains(term)) score++;
        }
        return score;
    }

    public List<Knowledge> all(){return db.query("SELECT Id,Title,Content,Category,Source FROM dbo.AI_Knowledge WHERE Active=1 ORDER BY Id",(r,i)->new Knowledge(r.getLong(1),r.getString(2),r.getString(3),Objects.toString(r.getString(4),""),Objects.toString(r.getString(5),"Nguồn chưa khai báo")));}
    public List<Knowledge> find(String question) {
        String query = normalize(question)
                .replaceAll("\\b(?:resume|so yeu nghe nghiep)\\b", "cv")
                .replaceAll("\\b(?:machine learing|machin learning)\\b", "machine learning")
                .replaceAll("\\bsinh vien moi ra truong\\b", "thuc tap");
        Set<String> terms = words(query);
        if (terms.isEmpty()) return List.of();
        record Match(Knowledge knowledge, int score) {}
        return all().stream()
                .map(item -> new Match(item, score(query, terms, item.title(), item.content())))
                .filter(match -> match.score() > 0)
                .sorted(Comparator.comparingInt(Match::score).reversed())
                .limit(4)
                .map(Match::knowledge)
                .toList();
    }
    void lockDocumentImport() {
        // The JDBC transaction can be lazy. Reading a table opens it before the transaction-owned lock.
        db.query("SELECT TOP (1) Id FROM dbo.AI_Knowledge", (row, index) -> row.getLong(1));
        Integer result = db.queryForObject("""
            DECLARE @result int;
            EXEC @result = sys.sp_getapplock
                @Resource = N'CareerPathBooking.AiDocumentImport', @LockMode = N'Exclusive',
                @LockOwner = N'Transaction', @LockTimeout = 5000;
            SELECT @result;
            """, Integer.class);
        if (result == null || result < 0) {
            throw new IllegalArgumentException("Kho kiến thức đang nhập tài liệu. Vui lòng thử lại sau.");
        }
    }

    public void save(Long id,String title,String content,String category,String source){
        if(title==null||title.isBlank()||title.length()>255||content==null||content.isBlank()||content.length()>12000||category==null||category.length()>100||source==null||source.length()>500)throw new IllegalArgumentException("Nội dung không hợp lệ (tiêu đề tối đa 255, nội dung tối đa 12000 ký tự).");
        if(id==null) db.update("INSERT dbo.AI_Knowledge(Title,Content,Category,Source) VALUES (?,?,?,?)",title,content,category,source);
        else if (db.update("UPDATE dbo.AI_Knowledge SET Title=?,Content=?,Category=?,Source=?,UpdatedAt=SYSDATETIME() WHERE Id=? AND Active=1",title,content,category,source,id) == 0) {
            throw new IllegalArgumentException("Kiến thức không còn khả dụng để chỉnh sửa.");
        }
    }
    public void disable(long id){db.update("UPDATE dbo.AI_Knowledge SET Active=0,UpdatedAt=SYSDATETIME() WHERE Id=?",id);}
}

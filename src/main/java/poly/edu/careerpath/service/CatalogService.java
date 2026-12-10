package poly.edu.careerpath.service;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import org.springframework.data.domain.*;
import poly.edu.careerpath.entity.*; import poly.edu.careerpath.repository.*; import poly.edu.careerpath.exception.BusinessException; import java.util.*;
@Service @RequiredArgsConstructor public class CatalogService {
    private final ConsultationPackageRepository packages;
    private final ConsultantRepository consultants;
    private final ConsultantPackageRepository relations;
    private final ConsultationCategoryRepository categories;
    public List<ConsultationCategory> categories(){return categories.findAllByOrderByNameAsc();}
    public List<ConsultationPackage> featured(){return packages.findTop6ByActiveTrueOrderByIdDesc();}
    public List<ConsultationPackage> popular(){return packages.popular(PageRequest.of(0,6));}
    public List<Consultant> consultants(){return consultants.findByActiveTrueOrderByFullNameAsc();}
    public List<ConsultationPackage> offerEligible(){return packages.offerEligible();}
    public long packageCount(){return packages.countByActiveTrue();}
    public Optional<ConsultationPackage> availablePackage(int id) {
        return packages.findById(id).filter(p -> Boolean.TRUE.equals(p.getActive()));
    }
    public ConsultationPackage get(int id) {
        return availablePackage(id).orElseThrow(() -> new BusinessException("Gói tư vấn không tồn tại hoặc đã ngừng cung cấp."));
    }
    public List<Consultant> availableConsultants(int packageId){return relations.findByConsultationPackage_Id(packageId).stream()
            .filter(r -> r.getConsultationPackage()!=null && Boolean.TRUE.equals(r.getConsultationPackage().getActive()))
            .map(ConsultantPackage::getConsultant).filter(Objects::nonNull)
            .filter(c -> Boolean.TRUE.equals(c.getActive()) && c.getId()!=null)
            .collect(java.util.stream.Collectors.toMap(Consultant::getId,c->c,(a,b)->a))
            .values().stream().sorted(Comparator.comparing(Consultant::getFullName,
                Comparator.nullsLast(java.text.Collator.getInstance(java.util.Locale.forLanguageTag("vi"))))
                .thenComparing(Consultant::getId)).toList();}
    public List<ConsultationPackage> related(ConsultationPackage p){return packages.findByCategory_IdAndActiveTrueAndIdNot(p.getCategory().getId(),p.getId()).stream().limit(3).toList();}
    public Page<ConsultationPackage> search(String keyword,String category,Double min,Double max,String sort,int page){
        if(min!=null && (!Double.isFinite(min)||min<0) || max!=null && (!Double.isFinite(max)||max<0) || min!=null && max!=null && min>max) throw new BusinessException("Khoảng giá không hợp lệ.");
        String field=switch(sort==null?"":sort){case "price-asc","price-desc"->"price"; case "name-asc","name-desc"->"name"; default->"id";};
        Sort.Direction direction=(sort!=null && sort.endsWith("asc"))?Sort.Direction.ASC:Sort.Direction.DESC;
        return packages.search(blankToNull(keyword),blankToNull(category),min,max,PageRequest.of(Math.max(0,page),6,Sort.by(direction,field)));
    }
    private String blankToNull(String s){return s==null||s.isBlank()?null:s.trim();}
}

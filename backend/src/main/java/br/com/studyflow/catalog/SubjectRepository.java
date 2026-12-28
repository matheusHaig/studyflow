package br.com.studyflow.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface SubjectRepository extends Repository<Subject, Long> {
    @Query("""
            select new br.com.studyflow.catalog.SubjectSummary(
                s.id, s.name, case when s.ownerId is null then true else false end, count(t.id))
            from Subject s
            left join Topic t on t.subjectId = s.id and (t.ownerId is null or t.ownerId = :ownerId)
            where s.ownerId is null or s.ownerId = :ownerId
            group by s.id, s.name, s.ownerId, s.nameKey
            order by s.nameKey
            """)
    List<SubjectSummary> visible(long ownerId);

    @Query("select count(s) > 0 from Subject s where s.id = :id and (s.ownerId is null or s.ownerId = :ownerId)")
    boolean visibleTo(long id, long ownerId);

    Optional<Subject> findByIdAndOwnerId(long id, long ownerId);

    boolean existsByOwnerIdIsNullAndNameKey(String nameKey);

    Subject save(Subject subject);
}

package br.com.studyflow.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface TopicRepository extends Repository<Topic, Long> {
    @Query("""
            select t from Topic t
            where t.subjectId = :subjectId and (t.ownerId is null or t.ownerId = :ownerId)
            order by t.nameKey
            """)
    List<Topic> visible(long subjectId, long ownerId);

    Optional<Topic> findByIdAndSubjectIdAndOwnerId(long id, long subjectId, long ownerId);

    boolean existsBySubjectIdAndOwnerIdIsNullAndNameKey(long subjectId, String nameKey);

    Topic save(Topic topic);
}

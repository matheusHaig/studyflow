package br.com.studyflow.catalog;

import java.util.List;

import br.com.studyflow.catalog.CatalogItem.ItemView;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile({"local", "prod"})
@Transactional
class CatalogService {
    private final SubjectRepository subjects;
    private final TopicRepository topics;

    CatalogService(SubjectRepository subjects, TopicRepository topics) {
        this.subjects = subjects;
        this.topics = topics;
    }

    @Transactional(readOnly = true)
    List<SubjectSummary> subjects(long ownerId) {
        return subjects.visible(ownerId);
    }

    @Transactional(readOnly = true)
    List<ItemView> topics(long ownerId, long subjectId) {
        requireVisibleSubject(ownerId, subjectId);
        return topics.visible(subjectId, ownerId).stream().map(CatalogItem::view).toList();
    }

    ItemView createSubject(long ownerId, String input) {
        return subjects.save(new Subject(ownerId, subjectName(input))).view();
    }

    ItemView createTopic(long ownerId, long subjectId, String input) {
        requireVisibleSubject(ownerId, subjectId);
        return topics.save(new Topic(subjectId, ownerId, topicName(subjectId, input))).view();
    }

    ItemView renameSubject(long ownerId, long subjectId, String input) {
        var subject = subjects.findByIdAndOwnerId(subjectId, ownerId).orElseThrow(CatalogError::unavailable);
        subject.rename(subjectName(input));
        return subject.view();
    }

    ItemView renameTopic(long ownerId, long subjectId, long topicId, String input) {
        var topic = topics.findByIdAndSubjectIdAndOwnerId(topicId, subjectId, ownerId)
                .orElseThrow(CatalogError::unavailable);
        topic.rename(topicName(subjectId, input));
        return topic.view();
    }

    private void requireVisibleSubject(long ownerId, long subjectId) {
        if (!subjects.visibleTo(subjectId, ownerId)) {
            throw CatalogError.unavailable();
        }
    }

    private CatalogName subjectName(String input) {
        var name = CatalogName.from(input);
        if (subjects.existsByOwnerIdIsNullAndNameKey(name.key())) {
            throw CatalogError.duplicate();
        }
        return name;
    }

    private CatalogName topicName(long subjectId, String input) {
        var name = CatalogName.from(input);
        if (topics.existsBySubjectIdAndOwnerIdIsNullAndNameKey(subjectId, name.key())) {
            throw CatalogError.duplicate();
        }
        return name;
    }
}

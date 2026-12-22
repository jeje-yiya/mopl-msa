package jejeyiya.mopl.content.content.service;

import jejeyiya.mopl.content.content.dto.ExternalContentCandidate;
import jejeyiya.mopl.content.content.entity.Content;
import jejeyiya.mopl.content.content.repository.ContentRepository;
import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

@Service
public class ExternalContentImportService {

    public enum ImportResult {
        IMPORTED,
        DUPLICATE,
        SKIPPED_NO_THUMBNAIL
    }

    private final ContentRepository contentRepository;
    private final TransactionTemplate transactionTemplate;

    public ExternalContentImportService(
        ContentRepository contentRepository,
        PlatformTransactionManager transactionManager
    ) {
        this.contentRepository = contentRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);

        this.transactionTemplate.setPropagationBehavior(
            TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    public ImportResult importOne(ExternalContentCandidate candidate) {
        if (candidate == null) {
            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }

        if (!StringUtils.hasText(candidate.thumbnailUrl())) {
            return ImportResult.SKIPPED_NO_THUMBNAIL;
        }

        validate(candidate);

        try {
            return transactionTemplate.execute(status -> {
                if (exists(candidate)) {
                    return ImportResult.DUPLICATE;
                }

                Content content = Content.create(
                    candidate.type(),
                    candidate.title(),
                    candidate.description(),
                    candidate.thumbnailUrl(),
                    candidate.tags(),
                    candidate.source(),
                    candidate.externalId()
                );

                contentRepository.saveAndFlush(content);

                return ImportResult.IMPORTED;
            });
        } catch (DataIntegrityViolationException ex) {
            boolean duplicate = Boolean.TRUE.equals(
                transactionTemplate.execute(status -> exists(candidate))
            );

            if (duplicate) {
                return ImportResult.DUPLICATE;
            }

            throw ex;
        }
    }

    private boolean exists(ExternalContentCandidate candidate) {
        return contentRepository.existsBySourceAndTypeAndExternalId(
            candidate.source(),
            candidate.type(),
            candidate.externalId()
        );
    }

    private void validate(ExternalContentCandidate candidate) {
        if (candidate.source() == null
            || candidate.type() == null
            || !StringUtils.hasText(candidate.externalId())
            || !StringUtils.hasText(candidate.title())
            || candidate.description() == null) {

            throw new MoplException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }
}

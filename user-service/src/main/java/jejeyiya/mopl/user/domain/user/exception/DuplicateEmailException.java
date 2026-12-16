package jejeyiya.mopl.user.domain.user.exception;

import jejeyiya.mopl.user.global.exception.ErrorCode;
import jejeyiya.mopl.user.global.exception.MoplException;

public class DuplicateEmailException extends MoplException {
    public DuplicateEmailException() {
        super(ErrorCode.DUPLICATE_EMAIL);
    }
}

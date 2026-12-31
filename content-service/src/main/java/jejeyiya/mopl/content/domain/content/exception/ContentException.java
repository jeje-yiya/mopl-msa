package jejeyiya.mopl.content.domain.content.exception;

import jejeyiya.mopl.content.global.exception.ErrorCode;
import jejeyiya.mopl.content.global.exception.MoplException;

import java.util.Map;

public class ContentException extends MoplException {

  public ContentException(ErrorCode errorCode, Map<String, String> details) {
    super(errorCode, details);
  }

  public ContentException(ErrorCode errorCode, Map<String, String> details, Throwable cause) {
    super(errorCode, details, cause);
  }

}

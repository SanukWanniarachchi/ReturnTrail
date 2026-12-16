package lk.nsbm.returntrail.matching.controller;
import lk.nsbm.returntrail.matching.service.AiUnavailableException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestControllerAdvice public class ApiExceptionHandler {
 @ExceptionHandler(AiUnavailableException.class) public ResponseEntity<Map<String,String>> unavailable(){return ResponseEntity.status(503).body(Map.of("code","AI_UNAVAILABLE"));}
}

package vn.demo.shop;
import com.fasterxml.jackson.core.JsonProcessingException; import com.fasterxml.jackson.databind.ObjectMapper;
final class Json { private static final ObjectMapper M=new ObjectMapper(); static String write(Object v){try{return M.writeValueAsString(v);}catch(JsonProcessingException e){throw new IllegalStateException(e);}} }

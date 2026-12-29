package com.smartinspect.repairs;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
@Service
public class PrivateObjectStorage {
 private final S3Client s3; private final String bucket;
 PrivateObjectStorage(S3Client s3,@Value("${smartinspect.storage.bucket:smartinspect-files}") String bucket){this.s3=s3;this.bucket=bucket;}
 public String store(String prefix,String contentType,byte[] bytes){String key=prefix+"/"+UUID.randomUUID();s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),RequestBody.fromBytes(bytes));return key;}
 public software.amazon.awssdk.core.ResponseBytes<software.amazon.awssdk.services.s3.model.GetObjectResponse> read(String key){return s3.getObjectAsBytes(software.amazon.awssdk.services.s3.model.GetObjectRequest.builder().bucket(bucket).key(key).build());}
}

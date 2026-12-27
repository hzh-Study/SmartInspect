package com.smartinspect.repairs;

import java.net.URI;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.core.sync.RequestBody;

@Configuration
class ObjectStorageConfiguration {
 @Bean S3Client s3Client(@Value("${smartinspect.storage.endpoint:http://127.0.0.1:8333}") String endpoint,
   @Value("${smartinspect.storage.access-key:}") String accessKey,@Value("${smartinspect.storage.secret-key:}") String secretKey){
  return S3Client.builder().endpointOverride(URI.create(endpoint)).region(Region.US_EAST_1)
    .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey,secretKey)))
    .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build()).build();
 }
}

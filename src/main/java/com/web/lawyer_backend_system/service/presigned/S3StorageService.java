package com.web.lawyer_backend_system.service.presigned;

import com.web.lawyer_backend_system.dto.presigned.PresignedUrlRequestDto;
import com.web.lawyer_backend_system.dto.presigned.PresignedUrlResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class S3StorageService {
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket-name:lawyer-documents-bucket}")
    private String bucketName;

    @Value("${aws.s3.region:us-east-1}")
    private String region;

    @Value("${aws.s3.endpoint:}")
    private String endpoint;

    public PresignedUrlResponseDto generatePresignedUrl(PresignedUrlRequestDto request) {
        String safeFileName = sanitizeFileName(request.getFileName());
        String uniqueFileName = UUID.randomUUID() + "_" + safeFileName;

        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(uniqueFileName)
                .contentType(request.getContentType())
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(15))
                .putObjectRequest(objectRequest)
                .build();

        String uploadUrl = s3Presigner.presignPutObject(presignRequest).url().toString();
        String permanentFileUrl = buildFileUrl(uniqueFileName);

        return PresignedUrlResponseDto.builder()
                .uploadUrl(uploadUrl)
                .fileKey(uniqueFileName)
                .fileUrl(permanentFileUrl)
                .build();
    }

    private String sanitizeFileName(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            return "file";
        }
        String normalized = fileName.replace("\\", "/");
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        String cleaned = baseName.replace("..", "_").replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.isBlank() ? "file" : cleaned;
    }

    private String buildFileUrl(String key) {
        if (StringUtils.hasText(endpoint)) {
            String normalizedEndpoint = endpoint.endsWith("/")
                    ? endpoint.substring(0, endpoint.length() - 1)
                    : endpoint;
            return String.format("%s/%s/%s", normalizedEndpoint, bucketName, key);
        }
        return String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
    }
}

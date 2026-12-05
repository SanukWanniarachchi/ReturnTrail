package lk.nsbm.lostfound.reports.report;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;

@Service
public class PhotoStorageService {

    public static final long MAX_FILE_SIZE_BYTES = 1024L * 1024L;
    private static final long MAX_IMAGE_PIXELS = 20_000_000L;
    private static final int MAX_IMAGE_SIDE = 8_000;

    private final Path storageRoot;

    @Autowired
    public PhotoStorageService(
            @Value("${reports.photo-storage-path:}") String configuredStoragePath) {
        String path = configuredStoragePath == null ? "" : configuredStoragePath.trim();
        if (path.isEmpty()) {
            this.storageRoot = Path.of(System.getProperty("user.home"),
                    ".returntrail", "reports", "photos").toAbsolutePath().normalize();
        } else {
            this.storageRoot = Path.of(path).toAbsolutePath().normalize();
        }
    }

    PhotoStorageService(Path storageRoot) {
        this.storageRoot = storageRoot.toAbsolutePath().normalize();
    }

    public String store(MultipartFile file, String photoId) {
        if (file == null || file.isEmpty()) {
            throw new InvalidPhotoException("Choose a non-empty image file.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new PhotoTooLargeException("Image files must be 1 MiB or smaller.");
        }

        String declaredType = file.getContentType();
        if (!"image/png".equalsIgnoreCase(declaredType)
                && !"image/jpeg".equalsIgnoreCase(declaredType)) {
            throw new InvalidPhotoException("Only PNG and JPEG images are accepted.");
        }

        try {
            byte[] contents = file.getBytes();
            if (contents.length == 0 || contents.length > MAX_FILE_SIZE_BYTES) {
                throw new PhotoTooLargeException("Image files must be 1 MiB or smaller.");
            }

            String extension = validateImage(contents, declaredType);
            String storageReference = photoId + "." + extension;
            Path target = storageRoot.resolve(storageReference).normalize();
            if (!target.startsWith(storageRoot)) {
                throw new InvalidPhotoException("Invalid image storage name.");
            }

            Files.createDirectories(storageRoot);
            Files.write(target, contents, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return storageReference;
        } catch (InvalidPhotoException | PhotoTooLargeException exception) {
            throw exception;
        } catch (IOException | InvalidPathException exception) {
            throw new PhotoStorageException("The image could not be stored.", exception);
        }
    }

    public void delete(String storageReference) {
        try {
            Path target = storageRoot.resolve(storageReference).normalize();
            if (!target.startsWith(storageRoot)) {
                throw new PhotoStorageException("Invalid image storage reference.");
            }
            Files.deleteIfExists(target);
        } catch (IOException | InvalidPathException exception) {
            throw new PhotoStorageException("The stored image could not be removed.", exception);
        }
    }

    public Path resolveStoredFile(String storageReference) {
        Path target = storageRoot.resolve(storageReference).normalize();
        if (!target.startsWith(storageRoot)) {
            throw new PhotoStorageException("Invalid image storage reference.");
        }
        return target;
    }

    private String validateImage(byte[] contents, String declaredType) {
        try (ImageInputStream imageInput = ImageIO.createImageInputStream(
                new ByteArrayInputStream(contents))) {
            if (imageInput == null) {
                throw new InvalidPhotoException("The uploaded file is not a valid image.");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw new InvalidPhotoException("The uploaded file is not a supported image.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                String expectedType;
                String extension;
                if ("png".equals(format)) {
                    expectedType = "image/png";
                    extension = "png";
                } else if ("jpeg".equals(format) || "jpg".equals(format)) {
                    expectedType = "image/jpeg";
                    extension = "jpg";
                } else {
                    throw new InvalidPhotoException("Only PNG and JPEG images are accepted.");
                }

                if (!expectedType.equalsIgnoreCase(declaredType)) {
                    throw new InvalidPhotoException("The image content does not match its file type.");
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_IMAGE_SIDE || height > MAX_IMAGE_SIDE
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new InvalidPhotoException("The image dimensions are too large.");
                }

                BufferedImage decoded = reader.read(0);
                if (decoded == null) {
                    throw new InvalidPhotoException("The uploaded file is not a valid image.");
                }
                return extension;
            } finally {
                reader.dispose();
            }
        } catch (InvalidPhotoException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new InvalidPhotoException("The uploaded file is not a valid image.");
        }
    }

    public static class InvalidPhotoException extends RuntimeException {
        public InvalidPhotoException(String message) {
            super(message);
        }
    }

    public static class PhotoTooLargeException extends RuntimeException {
        public PhotoTooLargeException(String message) {
            super(message);
        }
    }

    public static class PhotoStorageException extends RuntimeException {
        public PhotoStorageException(String message, Throwable cause) {
            super(message, cause);
        }

        public PhotoStorageException(String message) {
            super(message);
        }
    }
}

package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhotoStorageServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void storesValidPngUsingGeneratedIdAndIgnoresClientFilename() throws Exception {
        PhotoStorageService storage = new PhotoStorageService(temporaryDirectory);
        String photoId = "2729c1fa-2629-4245-ae83-2de39f12017a";
        MockMultipartFile image = new MockMultipartFile("file", "../../unsafe.png", "image/png", png());

        String reference = storage.store(image, photoId);

        assertEquals(photoId + ".png", reference);
        assertTrue(Files.isRegularFile(storage.resolveStoredFile(reference)));
        assertEquals(png().length, Files.size(storage.resolveStoredFile(reference)));
        assertFalse(Files.exists(temporaryDirectory.getParent().resolve("unsafe.png")));
    }

    @Test
    void rejectsContentThatDoesNotMatchDeclaredImageType() throws Exception {
        PhotoStorageService storage = new PhotoStorageService(temporaryDirectory);
        MockMultipartFile text = new MockMultipartFile("file", "photo.png", "image/png",
                "not an image".getBytes());

        assertThrows(PhotoStorageService.InvalidPhotoException.class,
                () -> storage.store(text, "2729c1fa-2629-4245-ae83-2de39f12017a"));
        try (var files = Files.list(temporaryDirectory)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void rejectsUnsupportedMimeType() {
        PhotoStorageService storage = new PhotoStorageService(temporaryDirectory);
        MockMultipartFile file = new MockMultipartFile("file", "photo.gif", "image/gif", new byte[]{1});

        assertThrows(PhotoStorageService.InvalidPhotoException.class,
                () -> storage.store(file, "2729c1fa-2629-4245-ae83-2de39f12017a"));
    }

    @Test
    void rejectsFilesLargerThanOneMebibyte() {
        PhotoStorageService storage = new PhotoStorageService(temporaryDirectory);
        MockMultipartFile file = new MockMultipartFile("file", "large.png", "image/png",
                new byte[(int) PhotoStorageService.MAX_FILE_SIZE_BYTES + 1]);

        assertThrows(PhotoStorageService.PhotoTooLargeException.class,
                () -> storage.store(file, "2729c1fa-2629-4245-ae83-2de39f12017a"));
    }

    private byte[] png() throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}

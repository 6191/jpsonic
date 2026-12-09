import com.tesshu.jpsonic.domain.model.MediaFile;
import java.util.Objects;

public class TestMediaFile {
    static void test(String path, String type,
                     String title, String expected) {

        MediaFile media = new MediaFile(
            1, path, null, "flac", type,
            320, 180, 0L,
            null, null, title, null,
            null, null, null, null,
            null, null, null, null
        );

        String actual = media.name();

        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(
                path + ": expected=" + expected
                + ", actual=" + actual);
        }

        System.out.println("OK: " + path + " -> " + actual);
    }

    public static void main(String[] args) {
        test("/music/Mrs. GREEN APPLE",
             "DIRECTORY", null, "Mrs. GREEN APPLE");

        test("/music/Mr.Children",
             "DIRECTORY", null, "Mr.Children");

        test("/music/坂本龍一",
             "DIRECTORY", null, "坂本龍一");

        test("/music/Album.Vol.1",
             "ALBUM", null, "Album.Vol.1");

        test("/music/Test.flac",
             "MUSIC", null, "Test");

        test("/music/Test.flac",
             "MUSIC", "My Song", "My Song");

        System.out.println("ALL TESTS PASSED");
    }
}

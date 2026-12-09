package repository.file;

import domain.model.Friendship;
import domain.model.FriendshipId;
import repository.FriendshipRepository;
import validation.ValidationStrategy;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** File-backed friendship repository; each line has the format firstUserId;secondUserId;friendshipDate. */
public final class FriendshipFileRepository extends AbstractFileRepository<FriendshipId, Friendship>
        implements FriendshipRepository {
    private static final DateTimeFormatter OUTPUT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** @param file path to users.txt @param validator friendship validation strategy */
    public FriendshipFileRepository(Path file, ValidationStrategy<Friendship> validator) {
        super(file, validator);
        loadExistingData();
    }

    @Override
    protected Friendship extractEntity(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 3)
            throw new IllegalArgumentException("Expected three fields: firstUserId;secondUserId;friendshipDate.");
        long firstId = Long.parseLong(fields[0].trim());
        long secondId = Long.parseLong(fields[1].trim());
        LocalDateTime date = LocalDateTime.parse(fields[2].trim(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new Friendship(firstId, secondId, date);
    }

    @Override
    protected String createEntityAsString(Friendship friendship) {
        return friendship.getFirstUserId() + ";" + friendship.getSecondUserId() + ";"
                + friendship.getDate().format(OUTPUT_FORMAT);
    }

}




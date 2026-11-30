package use_case.login;

import java.util.UUID;

public interface LoginUserDataAccessInterface {

    boolean existsByName(String username);

    UUID authenticate(String username, String password);
}
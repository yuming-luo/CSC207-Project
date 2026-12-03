package app;

import data_access.SupabaseRestClient;
import data_access.SupabaseStudyDataAccessObject;
import okhttp3.OkHttpClient;
import java.time.Clock;
import java.util.UUID;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import data_access.InMemoryFriendsDataAccessObject;
import data_access.InMemoryStudySessionDataAccessObject;
import data_access.SupabaseUserDataAccessObject;
import interface_adapter.ViewManagerModel;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import use_case.friends.FriendsDataAccessInterface;
import use_case.logout.LogoutInteractor;
import use_case.view_study_history.StudySessionDataAccessInterface;
import use_case.session.UserSession;
import view.ViewManager;
import api.GoogleCalendarData;
import java.util.concurrent.atomic.AtomicBoolean;

public class Main extends Application {

    private final UserSession userSession = new UserSession();
    private final SupabaseUserDataAccessObject userDao =
            new SupabaseUserDataAccessObject(userSession);
    private final GoogleCalendarData calendarDao = new GoogleCalendarData();
    // Preview discoverability is limited to accounts that signed in during this app run.
    private final Set<String> friendsPreviewUsers = ConcurrentHashMap.newKeySet();
    private final FriendsDataAccessInterface friendsDao =
            new InMemoryFriendsDataAccessObject(() -> List.copyOf(friendsPreviewUsers));
    private StackPane root;

    @Override
    public void start(Stage stage) {
        Font.loadFont(getClass().getResourceAsStream("/fonts/KronaOne-Regular.ttf"), 12);

        root = new StackPane();
        Scene scene = new Scene(root, 800, 500);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setTitle("Study Nook");
        stage.setScene(scene);
        showAuth();

        stage.setOnCloseRequest(event -> {
            Platform.exit();
            System.exit(0);
        });
        stage.show();
    }

    private void showAuth() {
        AuthBuilder auth = new AuthBuilder(userDao, userDao, userSession);
        root.getChildren().setAll(auth.build());

        auth.getLoginViewModel().addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())
                    && auth.getLoginViewModel().getState().isLoggedIn()) {
                String username = auth.getLoginViewModel().getState().getUsername().trim().toLowerCase(Locale.ROOT);
                UUID userId = userSession.getCurrentUserId();
                Platform.runLater(() -> showApp(userId, username));
            }
        });
    }

    private void showApp(UUID userId, String username) {
        if (userId == null || !userId.equals(userSession.getCurrentUserId())) {
            return;
        }
        friendsPreviewUsers.add(username);
        ContentPane content = new ContentPane();
        ViewManagerModel model = new ViewManagerModel();
        new ViewManager(content, model);

        SupabaseRestClient studyClient = new SupabaseRestClient(new OkHttpClient.Builder()
                .callTimeout(15, java.util.concurrent.TimeUnit.SECONDS).build(),
                userSession, userId);
        SupabaseStudyDataAccessObject goalDao = new SupabaseStudyDataAccessObject(studyClient, Clock.systemDefaultZone());
        StudySessionDataAccessInterface sessionDao = new InMemoryStudySessionDataAccessObject();

        AtomicBoolean calendarSessionActive = new AtomicBoolean(true);
        ContentBuilder builder = new ContentBuilder(content, goalDao, sessionDao)
                .addFocusSessionView()
                .addStudyGoalView()
                .addStudyHistoryView()
                .addCalendarView(userId.toString(), calendarDao, calendarDao,
                        () -> calendarSessionActive.get() && userId.equals(userSession.getCurrentUserId()))
                .addFriendsView(username, friendsDao);

        model.setState(builder.getNavItems().get(0).viewName());
        model.notifyViewChanged();

        AppFrame frame = new AppFrame(content, model, builder.getNavItems());
        frame.addLogoutListener(e -> {
            if (AppFrame.LOGOUT_CLICKED.equals(e.getPropertyName())) {
                calendarSessionActive.set(false);
                new LogoutInteractor(this::showAuth, userSession, userDao::signOut).execute();
            }
        });
        root.getChildren().setAll(frame);

    }

    public static void main(String[] args) {
        launch(args);
    }
}

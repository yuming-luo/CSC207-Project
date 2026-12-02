package app;

import interface_adapter.delete_study_goal.DeleteStudyGoalController;
import interface_adapter.delete_study_goal.DeleteStudyGoalPresenter;
import interface_adapter.set_study_goal.SetStudyGoalController;
import interface_adapter.set_study_goal.SetStudyGoalPresenter;
import interface_adapter.set_study_goal.SetStudyGoalViewModel;
import interface_adapter.view_study_history.ViewStudyHistoryController;
import interface_adapter.view_study_history.ViewStudyHistoryPresenter;
import interface_adapter.view_study_history.ViewStudyHistoryViewModel;
import javafx.embed.swing.SwingNode;
import javafx.scene.Node;
import use_case.delete_study_goal.DeleteStudyGoalDataAccessInterface;
import use_case.delete_study_goal.DeleteStudyGoalInteractor;
import use_case.session.CurrentUser;
import use_case.set_study_goal.SetStudyGoalDataAccessInterface;
import use_case.set_study_goal.SetStudyGoalInteractor;
import use_case.set_study_goal.SetStudyGoalOutputBoundary;
import use_case.view_study_history.*;
import view.NavItem;
import view.SetStudyGoalView;
import view.ViewStudyHistoryPanel;

import data_access.InMemoryDailyGoalTargetHistoryDataAccessObject;
import use_case.study_streak.DailyGoalTargetHistoryDataAccessInterface;

import data_access.InMemoryStudyStreakDataAccessObject;

import interface_adapter.study_streak.StudyStreakController;
import interface_adapter.study_streak.StudyStreakPresenter;
import interface_adapter.study_streak.StudyStreakViewModel;

import use_case.study_streak.StudyStreakCalculator;
import use_case.study_streak.StudyStreakDataAccessInterface;
import use_case.study_streak.StudyStreakInteractor;

import interface_adapter.study_goal_progress.StudyGoalProgressController;
import interface_adapter.study_goal_progress.StudyGoalProgressPresenter;
import interface_adapter.study_goal_progress.StudyGoalProgressViewModel;

import use_case.study_goal_progress.StudyGoalMinutesCalculator;
import use_case.study_goal_progress.StudyGoalProgressInteractor;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.ArrayList;

import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;

import interface_adapter.focus_session.FocusSessionController;
import interface_adapter.focus_session.FocusSessionPresenter;
import interface_adapter.focus_session.FocusSessionViewModel;
import use_case.focus_session.FocusSessionInteractor;
import use_case.focus_session.FocusSessionDataAccessInterface;
import view.FocusSessionView;
import java.util.HashMap;
import java.util.Map;

public class ContentBuilder {
    private final SetStudyGoalDataAccessInterface studyGoalDao;
    private final StudySessionDataAccessInterface studySessionDao;
    private final CurrentUser currentUser;


    private final ContentPane content;
    private final ArrayList<NavItem> navItems = new ArrayList<>();
    private final Map<String, Integer> focusSessionTimes = new HashMap<>();


    public ContentBuilder(
            ContentPane content,
            SetStudyGoalDataAccessInterface studyGoalDao,
            StudySessionDataAccessInterface sessionDao,
            CurrentUser currentUser) {
        this.content = content;
        this.studyGoalDao = studyGoalDao;
        this.studySessionDao = sessionDao;
        this.currentUser = currentUser;
    }

    public ArrayList<NavItem> getNavItems() {
        return navItems;
    }

    private void register(String label, String viewName, Node node) {
        content.addView(viewName, node);
        navItems.add(new NavItem(label, viewName));
    }

    private Node wrapSwing(JComponent view) {
        SwingNode node = new SwingNode();
        SwingUtilities.invokeLater(() -> node.setContent(view));
        return node;
    }

    public ContentBuilder addStudyGoalView() {
        // Shared history of DAILY goal target changes.
        DailyGoalTargetHistoryDataAccessInterface targetHistoryDao =
                new InMemoryDailyGoalTargetHistoryDataAccessObject();
        SetStudyGoalViewModel studyGoalViewModel = new SetStudyGoalViewModel();
        SetStudyGoalOutputBoundary presenter = new SetStudyGoalPresenter(studyGoalViewModel);
        SetStudyGoalInteractor interactor =
                new SetStudyGoalInteractor(
                        studyGoalDao,
                        presenter,
                        targetHistoryDao);
        SetStudyGoalController controller = new SetStudyGoalController(interactor);

        // Delete Study Goal components.
        DeleteStudyGoalPresenter deletePresenter = new DeleteStudyGoalPresenter(studyGoalViewModel);
        DeleteStudyGoalInteractor deleteInteractor =
                new DeleteStudyGoalInteractor(
                        (DeleteStudyGoalDataAccessInterface) studyGoalDao,
                        deletePresenter,
                        targetHistoryDao);
        DeleteStudyGoalController deleteController = new DeleteStudyGoalController(deleteInteractor);

        SetStudyGoalView view = new SetStudyGoalView(controller, deleteController, studyGoalViewModel);

        // Study Goal Progress components.
        StudyGoalProgressViewModel progressViewModel =
                new StudyGoalProgressViewModel();

        StudyGoalProgressPresenter progressPresenter =
                new StudyGoalProgressPresenter(progressViewModel);

        StudyGoalMinutesCalculator minutesCalculator =
                new StudyGoalMinutesCalculator(studySessionDao);

        StudyGoalProgressInteractor progressInteractor =
                new StudyGoalProgressInteractor(
                        studyGoalDao,
                        minutesCalculator,
                        progressPresenter);

        StudyGoalProgressController progressController =
                new StudyGoalProgressController(progressInteractor);

// Connect progress components to the existing Swing view.
        view.bindProgressViewModel(progressViewModel);
        view.bindProgressController(progressController);

        // Study Streak components.
        StudyStreakDataAccessInterface streakDao =
                new InMemoryStudyStreakDataAccessObject();

        StudyStreakViewModel streakViewModel =
                new StudyStreakViewModel();

        StudyStreakPresenter streakPresenter =
                new StudyStreakPresenter(streakViewModel);

        StudyStreakCalculator streakCalculator =
                new StudyStreakCalculator();


        StudyStreakInteractor streakInteractor =
                new StudyStreakInteractor(
                        streakDao,
                        studyGoalDao,
                        minutesCalculator,
                        streakCalculator,
                        streakPresenter,
                        targetHistoryDao);

        StudyStreakController streakController =
                new StudyStreakController(streakInteractor);

        // Connect streak components to the existing Swing view.
        view.bindStreakViewModel(streakViewModel);
        view.bindStreakController(streakController);

        Node studyGoalNode = wrapSwing(view);

// Position the Study Goal content at the top-left.
        StackPane.setAlignment(studyGoalNode, Pos.TOP_LEFT);

        register("Study Goal",
                studyGoalViewModel.VIEW_NAME,
                studyGoalNode);

        return this;
    }

    public ContentBuilder addStudyHistoryView() {
        // Add a sample session to test the DAO
        StudyHistoryEntry testSession = new StudyHistoryEntry(
                LocalDateTime.now(),
                50,
                "Coffee"
        );

        studySessionDao.addSession(testSession);

        ViewStudyHistoryViewModel studyHistoryViewModel = new ViewStudyHistoryViewModel();
        ViewStudyHistoryOutputBoundary presenter = new ViewStudyHistoryPresenter(studyHistoryViewModel);
        ViewStudyHistoryInputBoundary interactor = new ViewStudyHistoryInteractor(studySessionDao, presenter);
        ViewStudyHistoryController controller = new ViewStudyHistoryController(interactor);

        ViewStudyHistoryPanel view = new ViewStudyHistoryPanel(studyHistoryViewModel, controller);

        register("Study History", studyHistoryViewModel.VIEW_NAME, wrapSwing(view));
        return this;
    }

    public ContentBuilder addFocusSessionView() {

        FocusSessionViewModel viewModel =
                new FocusSessionViewModel();

        FocusSessionPresenter presenter =
                new FocusSessionPresenter(viewModel);

        FocusSessionDataAccessInterface dataAccess =
                (sessionId, elapsedSeconds) ->
                        focusSessionTimes.put(sessionId, elapsedSeconds);

        FocusSessionInteractor interactor =
                new FocusSessionInteractor(presenter, dataAccess);

        FocusSessionController controller =
                new FocusSessionController(interactor);

        FocusSessionView view = new FocusSessionView();

        view.setFocusSessionController(controller);
        view.setFocusSessionViewModel(viewModel);

        register("Focus Session", "focus session", view);

        return this;
    }
}

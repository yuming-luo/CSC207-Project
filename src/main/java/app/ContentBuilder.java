package app;

import interface_adapter.delete_study_goal.DeleteStudyGoalController;
import interface_adapter.delete_study_goal.DeleteStudyGoalPresenter;
import interface_adapter.google_calendar.CalendarController;
import interface_adapter.google_calendar.CalendarPresenter;
import interface_adapter.google_calendar.CalendarViewModel;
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
import use_case.set_study_goal.SetStudyGoalDataAccessInterface;
import use_case.set_study_goal.SetStudyGoalInteractor;
import use_case.set_study_goal.SetStudyGoalOutputBoundary;
import use_case.view_study_history.*;
import use_case.google_calendar.CalendarEventDataAccessInterface;
import use_case.google_calendar.CalendarInteractor;
import view.CalendarView;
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
import java.time.ZoneId;
import java.util.ArrayList;

import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;

public class ContentBuilder {
    private final SetStudyGoalDataAccessInterface studyGoalDao;
    private final StudySessionDataAccessInterface studySessionDao;


    private final ContentPane content;
    private final ArrayList<NavItem> navItems = new ArrayList<>();

    public ContentBuilder(ContentPane content,
                      SetStudyGoalDataAccessInterface studyGoalDao,
                      StudySessionDataAccessInterface sessionDao) {
        this.content = content;
        this.studyGoalDao = studyGoalDao;
        this.studySessionDao = sessionDao;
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

    public ContentBuilder addCalendarView(String userId, CalendarEventDataAccessInterface calendarDao) {
        ZoneId zone = ZoneId.systemDefault();
        CalendarViewModel viewModel = new CalendarViewModel();
        CalendarPresenter presenter = new CalendarPresenter(viewModel);
        CalendarController controller = new CalendarController(new CalendarInteractor(userId, zone, calendarDao, presenter));
        SwingNode node = new SwingNode();
        SwingUtilities.invokeLater(() -> node.setContent(new CalendarView(controller, viewModel, zone)));
        register("Calendar", CalendarViewModel.VIEW_NAME, node);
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
}

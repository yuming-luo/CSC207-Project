package use_case.focus_session;

import entity.FocusSession.FocusSession;
import java.util.UUID;
import entity.FocusSession.SessionState;

public class FocusSessionInteractor implements FocusSessionInputBoundary{

    private FocusSession currentSession;
    // This is a private attribute belonging to the implementor
    private final FocusSessionOutputBoundary outputBoundary;
    private String selectedDrink;
    private final FocusSessionDataAccessInterface dataAccess;
    private String sessionId;

    public FocusSessionInteractor(FocusSessionOutputBoundary outputBoundary, FocusSessionDataAccessInterface dataAccess) {
        this.outputBoundary = outputBoundary;
        this.dataAccess = dataAccess;
    }


    @Override
    public void start(FocusSessionInputData inputData) {
        this.sessionId = UUID.randomUUID().toString();
        this.currentSession = new FocusSession(
                inputData.getDuration(),
                inputData.getTimerMode()
        );
        this.selectedDrink = inputData.getDrink();
        this.currentSession.start();

        updateOutput();

    }

    @Override
    public void pause() {
        if (this.currentSession != null && this.currentSession.getState() == SessionState.RUNNING) {
            this.currentSession.pause();

           this.currentSession.pause();
           saveStudyTime();
        }
        updateOutput();
    }

    @Override
    public void resume() {
        if (this.currentSession != null && this.currentSession.getState() == SessionState.PAUSED) {
            this.currentSession.resume();
            if (this.currentSession.getState() == SessionState.ENDED) {
                saveStudyTime();
            }
        }
        updateOutput();
    }

    @Override
    public void end() {
        if (this.currentSession != null && (this.currentSession.getState() == SessionState.RUNNING
                || this.currentSession.getState() == SessionState.PAUSED)) {
            this.currentSession.checkPauseTimeout();
            this.currentSession.end();
            saveStudyTime();
        }
        updateOutput();
    }

    @Override
    public void updateElapsedTime(int secondsPassed) {
        if (this.currentSession != null && this.currentSession.getState() == SessionState.RUNNING) {
            this.currentSession.updateElapsedTime(secondsPassed);

            if (this.currentSession.getState() == SessionState.COMPLETED) {
                saveStudyTime();
            }
        }
        updateOutput();
    }

    @Override
    public void checkPauseTimeout() {
        if (this.currentSession != null && this.currentSession.getState() == SessionState.PAUSED) {
            this.currentSession.checkPauseTimeout();
            if (this.currentSession.getState() == SessionState.ENDED) {
                saveStudyTime();
            }
        }
        updateOutput();
    }

    private void updateOutput() {
        if (this.currentSession == null) {
            return;
        }
        FocusSessionOutputData outputData = new FocusSessionOutputData(
                this.currentSession.getState(),
                this.currentSession.getTimerType(),
                this.currentSession.getElapsedSeconds(),
                this.currentSession.getRemainingSeconds(),
                this.currentSession.getRemainingPausedSeconds(),
                this.currentSession.getSessionEndReason(),
                this.selectedDrink
        );
        if (this.currentSession == null) {
            return;
        }
        outputBoundary.prepareSuccessView(outputData);
    }

    private void saveStudyTime() {
        dataAccess.saveStudyTime(
                this.sessionId,
                this.currentSession.getElapsedSeconds()
        );
    }
}

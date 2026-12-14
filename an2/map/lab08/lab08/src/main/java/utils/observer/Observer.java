package utils.observer;

/** Receives notifications when an observed application service changes. */
public interface Observer {
    /**
     * Called after the observed object has completed a successful state change.
     *
     * @param source observable object that emitted the notification
     */
    void update(Observable source);
}

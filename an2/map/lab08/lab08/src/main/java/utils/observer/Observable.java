package utils.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Base class for services that publish successful state changes to UI observers. */
public abstract class Observable {
    private final List<Observer> observers = new CopyOnWriteArrayList<Observer>();

    /**
     * Registers an observer once.
     *
     * @param observer observer to register
     * @throws IllegalArgumentException when observer is null
     */
    public final void addObserver(Observer observer) {
        if (observer == null) {
            throw new IllegalArgumentException("Observer cannot be null.");
        }
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Removes a previously registered observer.
     *
     * @param observer observer to remove
     */
    public final void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    /** Notifies the registered observers after a successful state change. */
    protected final void notifyObservers() {
        observers.forEach(observer -> observer.update(this));
    }
}

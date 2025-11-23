import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;

public class Assignment1 {
    public static void main(String[] args) {
        List<Classroom> classrooms = new ArrayList<>();
        classrooms.add(new Classroom("W201", 60));
        classrooms.add(new Classroom("W202", 60));
        classrooms.add(new Classroom("W101", 20));
        classrooms.add(new Classroom("JS101", 30));
    }
}

class Student extends Thread {
    private final List<Classroom> classrooms;

    Student(List<Classroom> classrooms) {
        this.classrooms = classrooms;
    }

    boolean enter(Classroom classroom) {
        return classroom.tryEnterAsStudent();
    }

    boolean leave(Classroom classroom) {
        return classroom.tryLeaveAsStudent();
    }


    private void seat() throws InterruptedException {
        Thread.sleep(1500);
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                for (Classroom classroom : classrooms) {
                    if (enter(classroom)) {
                        boolean isSeated = true;
                        seat();
                        while (isSeated) {
                            isSeated = !leave(classroom);
                        }
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

class Visitor extends Thread {
    private final List<Classroom> classrooms;

    Visitor(List<Classroom> classrooms) {
        this.classrooms = classrooms;
    }

    boolean enter(Classroom classroom) {
        return classroom.tryEnterAsVisitor();
    }

    void leave(Classroom classroom) {
        classroom.leaveAsVisitor();
    }

    private void seat() throws InterruptedException {
        Thread.sleep(1500);
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                for (Classroom classroom : classrooms) {
                    if (enter(classroom)) {
                        seat();
                        leave(classroom);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

class Lecturer extends Thread {
    private final String name;
    private final List<Classroom> classrooms;

    public Lecturer(String name, List<Classroom> classrooms) {
        this.name = name;
        this.classrooms = classrooms;
    }

    public String getLecturerName() {
        return name;
    }

    public boolean enter(Classroom classroom) {
        return classroom.tryEnterAsLecturer(this);
    }

    public void leave(Classroom classroom) {
        classroom.leaveAsLecturer();
    }

    public void startLecture() throws InterruptedException {
        Thread.sleep(5000);
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                for (Classroom classroom : classrooms) {
                    if (enter(classroom)) {
                        startLecture();
                        leave(classroom);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

/**
 * Only one person can decide to enter or leave<br>
 * 4 seats are always reserved for visitor capacity<br>
 * If lecturer is present:<br>
 * <ul>
 *     <li>Students may not enter and may not leave</li>
 *     <li>Visitors may not enter</li>
 * </ul>
 */
class Classroom {
    private final String name;
    private final Semaphore studentSeats;
    private final Semaphore visitorSeats;
    private final Semaphore lecturerAccess = new Semaphore(1);
    private boolean lecturerPresent = false;
    private Lecturer currentLecturer;
    private int studentsInside = 0;
    private int visitorsInside = 0;

    public Classroom(String name, int capacity) {
        this.name = name;
        //lets assume that room size is always > 5 for simplicity
        this.studentSeats = new Semaphore(capacity - 4);
        this.visitorSeats = new Semaphore(4);
    }

    public String getName() {
        return name;
    }

    public synchronized boolean tryEnterAsLecturer(Lecturer lecturer) {
        if (!lecturerAccess.tryAcquire()) {
            return false;
        }
        lecturerPresent = true;
        currentLecturer = lecturer;
        return true;
    }

    public synchronized void leaveAsLecturer() {
        lecturerPresent = false;
        currentLecturer = null;
        lecturerAccess.release();
    }

    public synchronized Lecturer getCurrentLecturer() {
        return currentLecturer;
    }

    public synchronized boolean tryEnterAsStudent() {
        if (!lecturerPresent && studentSeats.tryAcquire()) {
            studentsInside++;
            return true;
        }
        return false;
    }

    public synchronized boolean tryLeaveAsStudent() {
        if (!lecturerPresent && studentsInside > 0) {
            studentsInside--;
            studentSeats.release();
            return true;
        }
        return false;
    }

    public synchronized boolean tryEnterAsVisitor() {
        if (!lecturerPresent && visitorSeats.tryAcquire()) {
            visitorsInside++;
            return true;
        }
        return false;
    }

    public synchronized boolean leaveAsVisitor() {
        if (visitorsInside > 0) {
            visitorsInside--;
            visitorSeats.release();
            return true;
        }
        return false;
    }

    public synchronized int getStudentCount() {
        return studentsInside;
    }

    public synchronized int getVisitorCount() {
        return visitorsInside;
    }
}
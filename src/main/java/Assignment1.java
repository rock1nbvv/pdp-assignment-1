import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;


/**
 * NOTE: wait 5-8 seconds for student threads to start work
 */
public class Assignment1 {
    public static void main(String[] args) {
        List<Classroom> classrooms = new ArrayList<>();
        classrooms.add(new Classroom("W201", 60));
        classrooms.add(new Classroom("W202", 60));
        classrooms.add(new Classroom("W101", 20));
        classrooms.add(new Classroom("JS101", 30));

        List<Lecturer> lecturers = new ArrayList<>();
        lecturers.add(new Lecturer("Osama", classrooms));
        lecturers.add(new Lecturer("Barry", classrooms));
        lecturers.add(new Lecturer("Faheem", classrooms));
        lecturers.add(new Lecturer("Alex", classrooms));
        lecturers.add(new Lecturer("Aqeel", classrooms));
        lecturers.add(new Lecturer("Waseem", classrooms));

        List<Student> students = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            students.add(new Student(classrooms));
        }

        List<Visitor> visitors = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            visitors.add(new Visitor(classrooms));
        }

        Monitor monitor = new Monitor(classrooms);

        lecturers.forEach(Thread::start);
        students.forEach(Thread::start);
        visitors.forEach(Thread::start);
        monitor.start();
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
                        seat();
                        while (!leave(classroom)) {
                            Thread.sleep(500);
                        }
                    }
                }
                Thread.sleep(200);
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
                Thread.sleep(200);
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

    public void startLecture() throws InterruptedException {
        Thread.sleep(5000);
    }

    public void leave(Classroom classroom) {
        classroom.leaveAsLecturer();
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
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

/**
 * Constraints:
 * - Only one lecturer in a classroom at any time.
 * - Assume room capacity
 * - Capacity is limited; 4 seats are reserved for visitors.
 * - If lecturer is present:
 *     - Students may not enter and may not leave.
 *     - Visitors may not enter.
 *   Visitors may leave while the lecturer is present.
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

    public synchronized boolean isLecturerPresent() {
        return lecturerPresent;
    }

    public synchronized boolean tryEnterAsStudent() {
        if (!lecturerPresent && studentSeats.tryAcquire()) {
            studentsInside++;
            return true;
        }
        return false;
    }

    public synchronized boolean tryLeaveAsStudent() {
        if (lecturerPresent) {
            return false;
        }
        if (studentsInside > 0) {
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

    public synchronized String getLecturerNameOrEmpty() {
        return currentLecturer != null ? currentLecturer.getLecturerName() : "";
    }
}

class Monitor extends Thread {
    private final List<Classroom> classrooms;

    Monitor(List<Classroom> classrooms) {
        this.classrooms = classrooms;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                printStatus();
                Thread.sleep(2000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void printStatus() {
        System.out.println("==================================================================================");
        System.out.println("Classroom\tLecturer\tInSession\tStudents\tVisitors");
        System.out.println("==================================================================================");
        for (Classroom c : classrooms) {
            String lecturerName = c.getLecturerNameOrEmpty();
            boolean inSession = c.isLecturerPresent();
            int students = c.getStudentCount();
            int visitors = c.getVisitorCount();

            if (lecturerName.isEmpty() && !inSession && students == 0 && visitors == 0) {
                System.out.printf("%s\t\t%s%n", c.getName(), "False");
            } else {
                System.out.printf(
                        "%s\t\t%s\t\t%s\t\t%d\t\t%d%n",
                        c.getName(),
                        lecturerName.isEmpty() ? "NONE" : lecturerName,
                        inSession,
                        students,
                        visitors
                );
            }
        }
        System.out.println();
    }
}

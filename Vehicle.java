: package Work;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class Vehicle {
    private final String regNo;
    private String ownerName;
    private String model;
    private int mileage;
    private LocalDate lastServiceDate;

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    public Vehicle(String regNo, String ownerName, String model, int mileage, LocalDate lastServiceDate) {
        this.regNo = Objects.requireNonNull(regNo);
        this.ownerName = Objects.requireNonNull(ownerName);
        this.model = Objects.requireNonNull(model);
        this.mileage = mileage;
        this.lastServiceDate = lastServiceDate;
    }

    public String getRegNo() { return regNo; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getMileage() { return mileage; }
    public void setMileage(int mileage) { this.mileage = mileage; }
    public LocalDate getLastServiceDate() { return lastServiceDate; }
    public void setLastServiceDate(LocalDate lastServiceDate) { this.lastServiceDate = lastServiceDate; }

    public void addMileage(int delta) { this.mileage += Math.max(0, delta); }

    public String shortInfo() {
        return regNo + " - " + model + " (" + ownerName + ")";
    }

    @Override
    public String toString() {
        return String.format("Vehicle{%s, owner=%s, model=%s, mileage=%d, lastService=%s}",
                regNo, ownerName, model, mileage,
                lastServiceDate == null ? "N/A" : lastServiceDate.format(DF));
    }
}
[9/10, 9:03 PM] 💟: package Work;

import java.util.*;

public class Mechanic {
    private static int SEQ = 1000;
    private final int mechId;
    private String name;
    private String grade;
    private final Set<ServiceType> skills = new HashSet<>();
    private final List<Integer> assignedJobs = new ArrayList<>();
    private int jobsCompletedToday = 0;
    private double hoursWorkedToday = 0.0;

    public Mechanic(String name, String grade, ServiceType... skills) {
        this.mechId = SEQ++;
        this.name = Objects.requireNonNull(name);
        this.grade = Objects.requireNonNull(grade);
        this.skills.addAll(Arrays.asList(skills));
    }

    public int getMechId() { return mechId; }
    public String getName() { return name; }
    public String getGrade() { return grade; }
    public Set<ServiceType> getSkills() { return Collections.unmodifiableSet(skills); }

    public void assignJob(ServiceJob job) {
        if (!assignedJobs.contains(job.getJobId())) {
            assignedJobs.add(job.getJobId());
        }
    }

    public void markWorked(double hours) {
        if (hours > 0) this.hoursWorkedToday += hours;
    }

    public void markCompleted() { this.jobsCompletedToday++; }

    public String productivityReport() {
        return String.format("Mechanic #%d %s | Grade: %s | Assigned: %d | Completed today: %d | Hours: %.1f",
                mechId, name, grade, assignedJobs.size(), jobsCompletedToday, hoursWorkedToday);
    }

    @Override
    public String toString() {
        return String.format("Mechanic{%d, %s, %s, skills=%s}", mechId, name, grade, skills);
    }
}
[9/10, 9:03 PM] 💟: package Work;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public abstract class ServiceJob {
    private static int SEQ = 1;
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    private final int jobId;
    private final Vehicle vehicle;
    private final ServiceType serviceType;
    protected final Map<String, Double> partsUsed = new LinkedHashMap<>();
    private JobStatus status = JobStatus.OPEN;
    private Mechanic assignedMechanic;
    private double laborHours = 0.0;
    private final LocalDate createdOn = LocalDate.now();

    protected static double BASE_LABOR_RATE = 600.0;
    protected static double TAX_RATE = 0.18;

    public ServiceJob(Vehicle vehicle, ServiceType type) {
        this.jobId = SEQ++;
        this.vehicle = Objects.requireNonNull(vehicle);
        this.serviceType = Objects.requireNonNull(type);
    }

    public void addPart(String partName, double price) {
        if (price > 0) partsUsed.put(partName, price);
    }

    public void setLaborHours(double hours) { this.laborHours = Math.max(0, hours); }

    public boolean assignMechanic(Mechanic mech) {
        if (this.assignedMechanic == null && mech != null) {
            this.assignedMechanic = mech;
            mech.assignJob(this);
            return true;
        }
        return false;
    }

    public boolean updateStatus(JobStatus newStatus) {
        if (newStatus == null) return false;
        if (this.status == newStatus) return true;

        switch (this.status) {
            case OPEN:
                if (newStatus == JobStatus.IN_PROGRESS) { this.status = newStatus; return true; }
                break;
            case IN_PROGRESS:
                if (newStatus == JobStatus.READY) { this.status = newStatus; return true; }
                break;
            case READY:
                if (newStatus == JobStatus.DELIVERED) { this.status = newStatus; return true; }
                break;
            case DELIVERED: return false;
        }
        return false;
    }

    protected double laborRatePerHour() { return BASE_LABOR_RATE; }
    protected double partsMarkup() { return 0.10; }

    public double calcLaborCost() { return laborRatePerHour() * laborHours; }
    public double calcPartsCost() {
        double sum = partsUsed.values().stream().mapToDouble(Double::doubleValue).sum();
        return sum * (1.0 + partsMarkup());
    }

    public double subtotal() { return calcLaborCost() + calcPartsCost(); }

    public String generateInvoice() { return generateInvoice(0.0); }

    public String generateInvoice(double couponPercent) {
        double sub = subtotal();
        double discount = Math.max(0.0, Math.min(couponPercent, 50.0)) / 100.0 * sub;
        double taxable = sub - discount;
        double tax = taxable * TAX_RATE;
        double total = taxable + tax;

        StringBuilder sb = new StringBuilder();
        sb.append("\n======= INVOICE #").append(jobId).append(" =======\n");
        sb.append("Date: ").append(createdOn.format(DF)).append("\n");
        sb.append("Vehicle: ").append(vehicle.shortInfo()).append("\n");
        sb.append("Service Type: ").append(serviceType).append("\n");
        sb.append("Mechanic: ").append(assignedMechanic == null ? "TBD" : assignedMechanic.getName()).append("\n");
        sb.append("Status: ").append(status).append("\n\n");

        sb.append("Parts Used:\n");
        if (partsUsed.isEmpty()) sb.append("  (none)\n");
        else for (Map.Entry<String, Double> e : partsUsed.entrySet())
            sb.append(String.format("  %-20s %8.2f\n", e.getKey(), e.getValue()));

        sb.append(String.format("\nLabor Hours: %.2f @ %.2f = %.2f\n",
                laborHours, laborRatePerHour(), calcLaborCost()));
        sb.append(String.format("Parts (incl. markup): %.2f\n", calcPartsCost()));
        sb.append(String.format("Subtotal: %.2f\n", sub));
        if (discount > 0) sb.append(String.format("Coupon (%.0f%%): -%.2f\n", couponPercent, discount));
        sb.append(String.format("Tax (%.0f%%): %.2f\n", TAX_RATE * 100, tax));
        sb.append(String.format("TOTAL DUE: %.2f\n", total));
        sb.append("==============================\n");

        return sb.toString();
    }

    public int getJobId() { return jobId; }
    public Vehicle getVehicle() { return vehicle; }
    public ServiceType getServiceType() { return serviceType; }
    public JobStatus getStatus() { return status; }
    public Mechanic getAssignedMechanic() { return assignedMechanic; }

    @Override
    public String toString() {
        return String.format("Job{%d, %s, %s, status=%s, labor=%.1fh}",
                jobId, vehicle.getRegNo(), serviceType, status, laborHours);
    }
}
[9/10, 9:03 PM] 💟: package Work;

public class BasicServiceJob extends ServiceJob {
    public BasicServiceJob(Vehicle vehicle, ServiceType type) {
        super(vehicle, type);
    }

    @Override
    protected double partsMarkup() { return 0.10; }
}
[9/10, 9:03 PM] 💟: package Work;

public class PremiumServiceJob extends ServiceJob {
    public PremiumServiceJob(Vehicle vehicle, ServiceType type) {
        super(vehicle, type);
    }

    @Override
    protected double laborRatePerHour() { return BASE_LABOR_RATE * 1.5; }

    @Override
    protected double partsMarkup() { return 0.20; }
}
[9/10, 9:04 PM] 💟: package Work;

import java.time.LocalDate;
import java.util.*;

public class WorkshopService {
    private final Map<String, Vehicle> vehicles = new HashMap<>();
    private final Map<Integer, ServiceJob> jobs = new LinkedHashMap<>();
    private final Map<Integer, Mechanic> mechanics = new LinkedHashMap<>();

    public Vehicle registerVehicle(String regNo, String owner, String model, int mileage, LocalDate lastService) {
        Vehicle v = new Vehicle(regNo, owner, model, mileage, lastService);
        vehicles.put(regNo, v);
        return v;
    }

    public Mechanic addMechanic(String name, String grade, ServiceType... skills) {
        Mechanic m = new Mechanic(name, grade, skills);
        mechanics.put(m.getMechId(), m);
        return m;
    }

    public ServiceJob createJob(String regNo, boolean premium, ServiceType type) {
        Vehicle v = vehicles.get(regNo);
        if (v == null) throw new IllegalArgumentException("Vehicle not registered: " + regNo);

        ServiceJob job = premium ? new PremiumServiceJob(v, type) : new BasicServiceJob(v, type);
        jobs.put(job.getJobId(), job);
        return job;
    }

    public boolean assignMechanic(int jobId, int mechId) {
        ServiceJob job = jobs.get(jobId);
        Mechanic mech = mechanics.get(mechId);
        if (job == null || mech == null) return false;
        return job.assignMechanic(mech);
    }

    public boolean updateJobStatus(int jobId, JobStatus status) {
        ServiceJob job = jobs.get(jobId);
        if (job == null) return false;
        boolean ok = job.updateStatus(status);
        if (ok && status == JobStatus.READY && job.getAssignedMechanic() != null) {
            job.getAssignedMechanic().markCompleted();
        }
        return ok;
    }

    public void addPartToJob(int jobId, String partName, double price) {
        ServiceJob job = jobs.get(jobId);
        if (job != null) job.addPart(partName, price);
    }

    public void setLaborHours(int jobId, double hours) {
        ServiceJob job = jobs.get(jobId);
        if (job != null) {
            job.setLaborHours(hours);
            if (job.getAssignedMechanic() != null)
                job.getAssignedMechanic().markWorked(hours);
        }
    }

    public String bill(int jobId) { return bill(jobId, 0.0); }

    public String bill(int jobId, double couponPercent) {
        ServiceJob job = jobs.get(jobId);
        if (job == null) return "Job not found: " + jobId;
        return job.generateInvoice(couponPercent);
    }

    public List<ServiceJob> listJobs() { return new ArrayList<>(jobs.values()); }

    public String dailyProductivityReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n=== Daily Mechanic Productivity ===\n");
        for (Mechanic m : mechanics.values())
            sb.append(m.productivityReport()).append("\n");
        return sb.toString();
    }
}
[9/10, 9:04 PM] 💟: package Work;

public enum JobStatus { OPEN, IN_PROGRESS, READY, DELIVERED }
[9/10, 9:04 PM] 💟: package Work;

public enum ServiceType { BASIC, PREMIUM, OIL_CHANGE, FULL_SERVICE, DETAILING }
[9/10, 9:04 PM] 💟: package Work;

import java.time.LocalDate;

public class WorkshopAppMain {
    public static void main(String[] args) {
        WorkshopService svc = new WorkshopService();

        Mechanic m1 = svc.addMechanic("Asha", "Senior",
                ServiceType.FULL_SERVICE, ServiceType.OIL_CHANGE);
        Mechanic m2 = svc.addMechanic("Rahul", "Master",
                ServiceType.PREMIUM, ServiceType.DETAILING);

        svc.registerVehicle("TN09AB1234", "Indhumathi", "Hyundai i20", 48000,
                LocalDate.now().minusMonths(8));
        svc.registerVehicle("TN10CD5678", "Karthik", "Honda City", 72000,
                LocalDate.now().minusMonths(4));

        ServiceJob j1 = svc.createJob("TN09AB1234", false, ServiceType.OIL_CHANGE);
        ServiceJob j2 = svc.createJob("TN10CD5678", true, ServiceType.FULL_SERVICE);

        svc.assignMechanic(j1.getJobId(), m1.getMechId());
        svc.assignMechanic(j2.getJobId(), m2.getMechId());

        svc.addPartToJob(j1.getJobId(), "Engine Oil", 2000);
        svc.setLaborHours(j1.getJobId(), 1.0);
        svc.addPartToJob(j2.getJobId(), "Service Kit", 5000);
        svc.setLaborHours(j2.getJobId(), 4.0);

        svc.updateJobStatus(j1.getJobId(), JobStatus.IN_PROGRESS);
        svc.updateJobStatus(j1.getJobId(), JobStatus.READY);

        System.out.println(svc.bill(j1.getJobId()));
        System.out.println(svc.bill(j2.getJobId(), 10.0));
        System.out.println(svc.dailyProductivityReport());
    }
}

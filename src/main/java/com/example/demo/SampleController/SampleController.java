package com.example.demo.SampleController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.itextpdf.kernel.geom.PageSize;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.UserEntity.AttendanceEntity;
import com.example.demo.UserEntity.CandidateEntity;
import com.example.demo.UserEntity.EmailLog;
import com.example.demo.UserEntity.InterviewEntity;
import com.example.demo.UserEntity.JobOpeningEntity;
import com.example.demo.UserEntity.SubscriptionEntity;
import com.example.demo.UserEntity.UserEntity;
import com.example.demo.UserEntity.loginEntity;
import com.example.demo.repository.AdminRepository;
import com.example.demo.repository.AttendanceRepository;
import com.example.demo.repository.CandidateRepository;
import com.example.demo.repository.EmailLogRepository;
import com.example.demo.repository.InterviewRepository;
import com.example.demo.repository.JobOpeningRepository;
import com.example.demo.repository.LoginRepository;
import com.example.demo.repository.SubscriptionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itextpdf.io.source.OutputStream;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.LineSeparator;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.renderer.DrawContext;
import com.itextpdf.layout.renderer.IRenderer;
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine;

import java.time.format.DateTimeFormatter;

import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;

import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
@Controller
public class SampleController {

    @Autowired private AdminRepository repo;
    @Autowired private LoginRepository lrepo;
    @Autowired private AttendanceRepository attendanceRepo;
    @Autowired private JobOpeningRepository jobRepo;
    @Autowired private CandidateRepository candidateRepo;
    @Autowired private InterviewRepository interviewRepo;
    @Autowired private SubscriptionRepository subscriptionRepo;
    @Autowired private JavaMailSender mailSender;
   
    
    @Value("${razorpay.key-id}") private String keyId;
    @Value("${razorpay.key-secret}") private String keySecret;
   
    private static final String UPLOAD_DIR1 = "uploads/resumes/";
    // ═══════════════════════════════════════════════════════
    //  HELPER — adds pagination + stats attributes to model
    // ═══════════════════════════════════════════════════════
    private void addPageAttributes(Model model, Page<UserEntity> page,
                                   int currentPage, String keyword) {
        model.addAttribute("students",      page.getContent());
        model.addAttribute("currentPage",   currentPage);
        model.addAttribute("totalPages",    page.getTotalPages());
        model.addAttribute("totalItems",    page.getTotalElements());
        model.addAttribute("keyword",       keyword);
        model.addAttribute("deptCount",     repo.countDistinctDepartments());
        model.addAttribute("activeCount",   repo.countByActiveTrue());
        model.addAttribute("inactiveCount", repo.countByActiveFalse());
    }

    private Page<UserEntity> getEmployeePage(int page, String keyword) {
        Pageable pageable = PageRequest.of(page, 5);
        if (keyword != null && !keyword.trim().isEmpty()) {
            return repo.searchEmployees(keyword, pageable);
        }
        return repo.findAll(pageable);
    }

    // ═══════════════════════════════════════════════════════
    //  ROOT  /
    // ═══════════════════════════════════════════════════════
    @GetMapping("/")
    public String root(HttpSession session) {
        if (session.getAttribute("loggedInUser") != null) {
            return "redirect:/dashboard";
        }
        return "index";
    }

    // ═══════════════════════════════════════════════════════
    //  AUTH — signup / login / logout
    // ═══════════════════════════════════════════════════════
    @GetMapping("/signup")
    public String signupPage(Model model) {
        model.addAttribute("user", new loginEntity());
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@ModelAttribute loginEntity user) {
        lrepo.save(user);
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
                        @RequestParam String password,
                        Model model,
                        HttpSession session) {

        loginEntity user = lrepo.findByEmail(email);

        if (user != null && user.getPassword().equals(password)) {

            // Record last-login timestamp
            user.setLastLogin(LocalDateTime.now());
            lrepo.save(user);

            // Store in session
            session.setAttribute("loggedInUser", user);

            // Check subscription plan
            if (user.getPlan() == null ||
                user.getPlan().isEmpty()) {

                return "redirect:/subscription";
            }

            return "redirect:/dashboard";
        }

        model.addAttribute("error", "Invalid email or password");
        return "login";
    }
   
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    // ═══════════════════════════════════════════════════════
    //  DASHBOARD
    // ═══════════════════════════════════════════════════════
    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "") String keyword,
                            HttpSession session,
                            Model model) {

        loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
        if (sessionUser == null) return "redirect:/login";

        model.addAttribute("sessionUser", sessionUser);
        Page<UserEntity> empPage = getEmployeePage(page, keyword);
        addPageAttributes(model, empPage, page, keyword);
        return "retrive";
    }

    // ═══════════════════════════════════════════════════════
    //  EMPLOYEE LIST  /students
    // ═══════════════════════════════════════════════════════
    @GetMapping("/students")
    public String getStudents(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "") String keyword,
                              HttpSession session,
                              Model model) {

        loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
        if (sessionUser == null) return "redirect:/login";

        model.addAttribute("sessionUser", sessionUser);
        Page<UserEntity> empPage = getEmployeePage(page, keyword);
        addPageAttributes(model, empPage, page, keyword);
        return "retrive";
    }

    // ═══════════════════════════════════════════════════════
    //  SAVE NEW EMPLOYEE
    // ═══════════════════════════════════════════════════════
    @PostMapping("/save")
    public String saveEmployee(@ModelAttribute UserEntity user) {
        user.setActive(true);
        repo.save(user);
        return "redirect:/students";
    }

    // ═══════════════════════════════════════════════════════
    //  DELETE EMPLOYEE
    // ═══════════════════════════════════════════════════════
    @GetMapping("/delete/{id}")
    public String deleteById(@PathVariable Long id) {
        repo.deleteById(id);
        return "redirect:/students";
    }

    // ═══════════════════════════════════════════════════════
    //  TOGGLE ACTIVE STATUS (AJAX)
    // ═══════════════════════════════════════════════════════
    @PostMapping("/toggle-status/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleStatus(@PathVariable Long id) {
        UserEntity user = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + id));
        user.setActive(!user.isActive());
        repo.save(user);
        Map<String, Object> result = new HashMap<>();
        result.put("id",     user.getId());
        result.put("active", user.isActive());
        return ResponseEntity.ok(result);
    }

    // ═══════════════════════════════════════════════════════
    //  GET EMPLOYEE FOR EDIT MODAL (AJAX)
    // ═══════════════════════════════════════════════════════
    @GetMapping("/employee/{id}")
    @ResponseBody
    public ResponseEntity<UserEntity> getEmployee(@PathVariable Long id) {
        UserEntity user = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + id));
        return ResponseEntity.ok(user);
    }

    // ═══════════════════════════════════════════════════════
    //  UPDATE EMPLOYEE
    // ═══════════════════════════════════════════════════════
    @PostMapping("/update")
    public String updateEmployee(@ModelAttribute("employee") UserEntity user) {
        repo.findById(user.getId()).ifPresent(existing -> user.setActive(existing.isActive()));
        repo.save(user);
        return "redirect:/students";
    }

    // ═══════════════════════════════════════════════════════
    //  DEPARTMENTS PAGE
    // ═══════════════════════════════════════════════════════
    @GetMapping("/departments")
    public String departments(@RequestParam(defaultValue = "") String keyword,
                              @RequestParam(defaultValue = "") String department,
                              HttpSession session,
                              Model model) {

        loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
        if (sessionUser == null) return "redirect:/login";
        model.addAttribute("sessionUser", sessionUser);

        List<Object[]> rawData = keyword.isEmpty()
                ? repo.findDepartmentCounts()
                : repo.findDepartmentCountsByKeyword(keyword);

        List<Map<String, Object>> deptList = new ArrayList<>();
        for (Object[] row : rawData) {
            String deptName = (String) row[0];
            Long   count    = (Long)   row[1];
            if (!department.isEmpty() && !deptName.equalsIgnoreCase(department)) continue;
            Map<String, Object> map = new HashMap<>();
            map.put("name",  deptName);
            map.put("count", count);
            deptList.add(map);
        }

        model.addAttribute("deptList",      deptList);
        model.addAttribute("allDepts",      repo.findAllDepartments());
        model.addAttribute("totalDepts",    repo.countDistinctDepartments());
        model.addAttribute("keyword",       keyword);
        model.addAttribute("selectedDept",  department);
        return "department";
    }

    // ═══════════════════════════════════════════════════════
    //  EMPLOYEES PAGE
    // ═══════════════════════════════════════════════════════
    @GetMapping("/employees")
    public String employeePage(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "") String keyword,
                               HttpSession session,
                               Model model) {

        loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
        if (sessionUser == null) return "redirect:/login";
        model.addAttribute("sessionUser", sessionUser);

        Page<UserEntity> empPage = getEmployeePage(page, keyword);
        addPageAttributes(model, empPage, page, keyword);   // <-- adds activeCount, inactiveCount, deptCount, totalItems, totalPages, keyword, students
        return "employee";
    }

    // ═══════════════════════════════════════════════════════
    //  SETTINGS PAGE
    // ═══════════════════════════════════════════════════════
    @GetMapping("/sett")
    public String settingsPage(HttpSession session, Model model) {

        loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
        if (sessionUser == null) return "redirect:/login";

        // Always refresh from DB
        loginEntity freshUser = lrepo.findById(sessionUser.getId()).orElse(sessionUser);
        session.setAttribute("loggedInUser", freshUser);
        model.addAttribute("sessionUser", freshUser);
        return "settings";
    }

    // ═══════════════════════════════════════════════════════
    //  SETTINGS — UPDATE PROFILE (name, email, photo)
    // ═══════════════════════════════════════════════════════
    @PostMapping("/settings/update-profile")
    public String updateProfile(
            @RequestParam("userId") Long userId,
            @RequestParam("name")   String name,
            @RequestParam("email")  String email,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            HttpSession session) throws IOException {

        loginEntity user = lrepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        user.setName(name.trim());
        user.setEmail(email.trim());

        if (photo != null && !photo.isEmpty()) {
            String mime   = photo.getContentType();
            String b64    = Base64.getEncoder().encodeToString(photo.getBytes());
            user.setPhotoBase64("data:" + mime + ";base64," + b64);
        }

        lrepo.save(user);
        session.setAttribute("loggedInUser", user);
        return "redirect:/sett?success=profile";
    }

    // ═══════════════════════════════════════════════════════
    //  SETTINGS — CHANGE PASSWORD
    // ═══════════════════════════════════════════════════════
    @PostMapping("/settings/change-password")
    public String changePassword(
            @RequestParam("userId")          Long userId,
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword")     String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpSession session,
            RedirectAttributes ra) {

        loginEntity user = lrepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        if (!user.getPassword().equals(currentPassword)) {
            ra.addFlashAttribute("passwordError", "Current password is incorrect.");
            return "redirect:/sett";
        }
        if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("passwordError", "New passwords do not match.");
            return "redirect:/sett";
        }
        if (newPassword.length() < 8) {
            ra.addFlashAttribute("passwordError", "Password must be at least 8 characters.");
            return "redirect:/sett";
        }

        user.setPassword(newPassword);
        lrepo.save(user);
        session.setAttribute("loggedInUser", user);
        ra.addFlashAttribute("passwordSuccess", "Password updated successfully!");
        return "redirect:/sett";
    }

    // ═══════════════════════════════════════════════════════
    //  DOWNLOAD — PDF
    // ═══════════════════════════════════════════════════════
    @GetMapping("/download/pdf")
    public void downloadPdf(HttpServletResponse response) throws Exception {

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=employees.pdf");

        PdfWriter   writer = new PdfWriter(response.getOutputStream());
        PdfDocument pdf    = new PdfDocument(writer);
        pdf.setDefaultPageSize(PageSize.A4.rotate());
        Document document  = new Document(pdf);
        document.setMargins(30, 36, 30, 36);

        // ── Brand Colors (Prowesstics dark-navy theme) ─────────────────
        DeviceRgb navyDark   = new DeviceRgb(15,  23,  42);   // #0f172a
        DeviceRgb navyMid    = new DeviceRgb(30,  41,  59);   // #1e293b
        DeviceRgb accentGreen= new DeviceRgb(34, 197,  94);   // #22c55e  (matches card-header)
        DeviceRgb white      = new DeviceRgb(255,255, 255);
        DeviceRgb lightGrey  = new DeviceRgb(241,245, 249);   // #f1f5f9
        DeviceRgb mutedText  = new DeviceRgb(148,163, 184);   // #94a3b8

        // ── HEADER BAND ────────────────────────────────────────────────
        // Dark full-width banner mimicking the login page gradient header
        Table headerBand = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth()
                .setBackgroundColor(navyDark)
                .setMarginBottom(0);

        Cell headerCell = new Cell()
                .setBorder(Border.NO_BORDER)
                .setPadding(18)
                .setBackgroundColor(navyDark);

        // "PROWESSTICS" in green — matches brand accent
        Paragraph brandName = new Paragraph("PROWESSTICS")
                .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD))
                .setFontSize(22)
                .setFontColor(accentGreen)
                .setMarginBottom(2);

        Paragraph subTitle = new Paragraph("Employee Report")
                .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA))
                .setFontSize(12)
                .setFontColor(white)
                .setMarginBottom(0);

        // Timestamp line
        String generatedAt = "Generated: " +
                java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
        Paragraph ts = new Paragraph(generatedAt)
                .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA))
                .setFontSize(9)
                .setFontColor(mutedText)
                .setMarginTop(4);

        headerCell.add(brandName).add(subTitle).add(ts);
        headerBand.addCell(headerCell);
        document.add(headerBand);

        // ── Green accent rule under header ─────────────────────────────
        document.add(new LineSeparator(new SolidLine(3f))
                .setStrokeColor(accentGreen)
                .setMarginBottom(14));

        // ── Stat summary row ───────────────────────────────────────────
        List<UserEntity> all = repo.findAll();
        long activeCount   = all.stream().filter(UserEntity::isActive).count();
        long inactiveCount = all.size() - activeCount;

        Table statsRow = new Table(UnitValue.createPercentArray(new float[]{1,1,1}))
                .useAllAvailableWidth()
                .setMarginBottom(16);

        for (String[] stat : new String[][]{
                {"Total Employees", String.valueOf(all.size())},
                {"Active",          String.valueOf(activeCount)},
                {"Inactive",        String.valueOf(inactiveCount)}
        }) {
            Cell sc = new Cell()
                    .setBackgroundColor(navyMid)
                    .setBorder(Border.NO_BORDER)
                    .setPadding(10)
                    .setMargin(3);
            sc.add(new Paragraph(stat[0])
                    .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA))
                    .setFontSize(8)
                    .setFontColor(mutedText));
            sc.add(new Paragraph(stat[1])
                    .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD))
                    .setFontSize(18)
                    .setFontColor(accentGreen));
            statsRow.addCell(sc);
        }
        document.add(statsRow);

        // ── DATA TABLE ─────────────────────────────────────────────────
        float[] colWidths = {35, 100, 145, 90, 100, 75, 65, 120, 55};
        Table table = new Table(UnitValue.createPointArray(colWidths))
                .useAllAvailableWidth();

        // Header row — navy background, green text
        for (String h : new String[]{"ID","Name","Email","Department",
                                      "Designation","Phone","Salary","Address","Status"}) {
            table.addHeaderCell(
                new Cell()
                    .setBackgroundColor(navyDark)
                    .setBorderBottom(new SolidBorder(accentGreen, 2))
                    .setBorderTop(Border.NO_BORDER)
                    .setBorderLeft(Border.NO_BORDER)
                    .setBorderRight(Border.NO_BORDER)
                    .setPaddingTop(8).setPaddingBottom(8)
                    .setPaddingLeft(6).setPaddingRight(6)
                    .add(new Paragraph(h)
                            .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD))
                            .setFontSize(8)
                            .setFontColor(white))
            );
        }

        // Data rows — alternating light/white
        boolean alt = false;
        for (UserEntity e : all) {
            DeviceRgb rowBg = alt ? lightGrey : white;
            alt = !alt;

            String[] vals = {
                String.valueOf(e.getId()),
                e.getName()        != null ? e.getName()        : "",
                e.getEmail()       != null ? e.getEmail()       : "",
                e.getDepartment()  != null ? e.getDepartment()  : "",
                e.getDesignation() != null ? e.getDesignation() : "",
                e.getPhone()       != null ? e.getPhone()       : "",
                "₹" + String.format("%,.0f", e.getSalary()),
                e.getAddress()     != null ? e.getAddress()     : "",
                e.isActive() ? "Active" : "Inactive"
            };

            for (int i = 0; i < vals.length; i++) {
                boolean isStatus = (i == 8);
                DeviceRgb textColor = isStatus
                        ? (e.isActive() ? new DeviceRgb(34,197,94) : new DeviceRgb(239,68,68))
                        : new DeviceRgb(30, 41, 59);   // navyMid for normal text

                table.addCell(
                    new Cell()
                        .setBackgroundColor(rowBg)
                        .setBorder(Border.NO_BORDER)
                        .setBorderBottom(new SolidBorder(new DeviceRgb(226,232,240), 0.5f))
                        .setPaddingTop(7).setPaddingBottom(7)
                        .setPaddingLeft(6).setPaddingRight(6)
                        .add(new Paragraph(vals[i])
                                .setFont(PdfFontFactory.createFont(
                                    isStatus ? StandardFonts.HELVETICA_BOLD : StandardFonts.HELVETICA))
                                .setFontSize(8)
                                .setFontColor(textColor))
                );
            }
        }
        document.add(table);

        // ── FOOTER ─────────────────────────────────────────────────────
        document.add(new LineSeparator(new SolidLine(1f))
                .setStrokeColor(mutedText)
                .setMarginTop(18));
        document.add(new Paragraph("Prowesstics HR Management  •  Confidential")
                .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA))
                .setFontSize(8)
                .setFontColor(mutedText)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(6));

        document.close();
    }
    // ═══════════════════════════════════════════════════════
    //  DOWNLOAD — EXCEL
    // ═══════════════════════════════════════════════════════
    @GetMapping("/download/excel")
    public void downloadExcel(HttpServletResponse response) throws Exception {
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition", "attachment; filename=employees.xlsx");
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            XSSFSheet sheet = wb.createSheet("Employees");
            String[] headers = {"ID","Name","Email","Department","Designation","Phone","Salary","Address","Status"};
            Row hRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) hRow.createCell(i).setCellValue(headers[i]);
            int r = 1;
            for (UserEntity e : repo.findAll()) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(e.getId());
                row.createCell(1).setCellValue(e.getName());
                row.createCell(2).setCellValue(e.getEmail());
                row.createCell(3).setCellValue(e.getDepartment());
                row.createCell(4).setCellValue(e.getDesignation());
                row.createCell(5).setCellValue(e.getPhone());
                row.createCell(6).setCellValue(e.getSalary());
                row.createCell(7).setCellValue(e.getAddress());
                row.createCell(8).setCellValue(e.isActive() ? "Active" : "Inactive");
            }
            wb.write(response.getOutputStream());
        }
    }

    // ═══════════════════════════════════════════════════════
    //  DOWNLOAD — WORD
    // ═══════════════════════════════════════════════════════
    @GetMapping("/download/word")
    public void downloadWord(HttpServletResponse response) throws Exception {
        response.setContentType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        response.setHeader("Content-Disposition", "attachment; filename=employees.docx");
        try (XWPFDocument doc = new XWPFDocument()) {
            XWPFRun titleRun = doc.createParagraph().createRun();
            titleRun.setText("Employee Report");
            titleRun.setBold(true);
            for (UserEntity e : repo.findAll())
                doc.createParagraph().createRun().setText(formatEmployee(e));
            doc.write(response.getOutputStream());
        }
    }

    private String formatEmployee(UserEntity e) {
        return "ID: " + e.getId()
             + " | Name: "        + e.getName()
             + " | Email: "       + e.getEmail()
             + " | Dept: "        + e.getDepartment()
             + " | Designation: " + e.getDesignation()
             + " | Phone: "       + e.getPhone()
             + " | Salary: "      + e.getSalary()
             + " | Address: "     + e.getAddress()
             + " | Status: "      + (e.isActive() ? "Active" : "Inactive");
    }
    
    
  
public static final String PRESENT  = "PRESENT";
public static final String ABSENT   = "ABSENT";
public static final String HALF_DAY = "HALF_DAY";
public static final String LEAVE    = "LEAVE";
private static final String UPLOAD_DIR = null;

// ═══════════════════════════════════════════════════════════════════════
//  DTO — flattened view that attendance.html iterates with th:each
// ═══════════════════════════════════════════════════════════════════════
public static class AttendanceRecord {
    private Long      employeeId;
    private String    employeeName;
    private String    department;
    private String    designation;
    private LocalDate date;
    private String    status;
    private String    markedBy;

    public AttendanceRecord(UserEntity emp, AttendanceEntity att, LocalDate date) {
        this.employeeId   = emp.getId();
        this.employeeName = emp.getName();
        this.department   = emp.getDepartment();
        this.designation  = emp.getDesignation();
        this.date         = date;
        this.status       = att != null ? att.getStatus()   : ABSENT;
        this.markedBy     = att != null ? att.getMarkedBy() : "—";
    }

    // Getters (Thymeleaf requires them)
    public Long      getEmployeeId()   { return employeeId; }
    public String    getEmployeeName() { return employeeName; }
    public String    getDepartment()   { return department; }
    public String    getDesignation()  { return designation; }
    public LocalDate getDate()         { return date; }
    public String    getStatus()       { return status; }
    public String    getMarkedBy()     { return markedBy; }
}

// ═══════════════════════════════════════════════════════════════════════
//  MAIN PAGE  GET /attendance
// ═══════════════════════════════════════════════════════════════════════
@GetMapping("/attendance")
public String attendancePage(
        @RequestParam(defaultValue = "")  String keyword,
        @RequestParam(defaultValue = "")  String department,
        @RequestParam(defaultValue = "")  String status,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue = "0") int page,
        HttpSession session,
        Model model) {

    // ── session guard ────────────────────────────────────────────────
    loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
    if (sessionUser == null) return "redirect:/login";
    model.addAttribute("sessionUser", sessionUser);

    // ── resolve target date (default = today) ────────────────────────
    LocalDate targetDate = (date != null) ? date : LocalDate.now();

    // ── load employees (filtered) ────────────────────────────────────
    List<UserEntity> employees = fetchFilteredEmployees(keyword, department);

    // ── build AttendanceRecord list ──────────────────────────────────
    List<AttendanceRecord> allRecords = buildRecords(employees, targetDate, status);

    // ── manual pagination (5 per page) ───────────────────────────────
    int pageSize   = 5;
    int totalItems = allRecords.size();
    int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / pageSize));
    int safePage   = Math.max(0, Math.min(page, totalPages - 1));
    int fromIdx    = safePage * pageSize;
    int toIdx      = Math.min(fromIdx + pageSize, totalItems);
    List<AttendanceRecord> pageRecords = allRecords.subList(fromIdx, toIdx);

    // ── stat counts (across ALL records for the day, not just page) ──
    long presentCount  = countByStatus(allRecords, PRESENT);
    long absentCount   = countByStatus(allRecords, ABSENT);
    long halfdayCount  = countByStatus(allRecords, HALF_DAY);
    long leaveCount    = countByStatus(allRecords, LEAVE);
    long totalEmployees = repo.count();

    // ── model attributes (names match attendance.html th: expressions) ─
    model.addAttribute("attendanceRecords", pageRecords);
    model.addAttribute("currentPage",       safePage);
    model.addAttribute("totalPages",        totalPages);
    model.addAttribute("totalItems",        totalItems);
    model.addAttribute("keyword",           keyword);
    model.addAttribute("selectedDate",      targetDate.toString());
    model.addAttribute("selectedDept",      department);
    model.addAttribute("selectedStatus",    status);
    model.addAttribute("allDepts",          repo.findAllDepartments());
    model.addAttribute("totalEmployees",    totalEmployees);
    model.addAttribute("presentCount",      presentCount);
    model.addAttribute("absentCount",       absentCount);
    model.addAttribute("halfdayCount",      halfdayCount);
    model.addAttribute("leaveCount",        leaveCount);

    return "attendance";
}

// ═══════════════════════════════════════════════════════════════════════
//  SAVE SINGLE  POST /attendance/save  (AJAX — called by autoSave())
// ═══════════════════════════════════════════════════════════════════════
@PostMapping("/attendance/save")
@ResponseBody
public ResponseEntity<Map<String, Object>> saveSingle(
        @RequestBody Map<String, String> payload,
        HttpSession session) {

    Map<String, Object> result = new HashMap<>();
    try {
        Long      empId  = Long.parseLong(payload.get("employeeId"));
        LocalDate date   = LocalDate.parse(payload.get("date"));
        String    status = payload.get("status");

        // Upsert: find existing record or create new
        AttendanceEntity record = attendanceRepo
                .findByEmployeeIdAndDate(empId, date)
                .orElse(new AttendanceEntity());

        record.setEmployeeId(empId);
        record.setDate(date);
        record.setStatus(status);

        // Capture who marked it (from session)
        loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
        record.setMarkedBy(sessionUser != null ? sessionUser.getName() : "HR Admin");

        attendanceRepo.save(record);

        result.put("success", true);
        result.put("message", "Attendance saved for Employee #" + empId);
    } catch (Exception e) {
        result.put("success", false);
        result.put("message", "Error: " + e.getMessage());
    }
    return ResponseEntity.ok(result);
}

// ═══════════════════════════════════════════════════════════════════════
//  SAVE ALL  POST /attendance/save-all  (AJAX — called by saveAllAttendance())
// ═══════════════════════════════════════════════════════════════════════
@PostMapping("/attendance/mark-all")
@ResponseBody
public ResponseEntity<Map<String, Object>> markAll(
        @RequestBody Map<String, String> payload,
        HttpSession session) {

    String    status  = payload.get("status");
    LocalDate date    = LocalDate.parse(payload.get("date"));
    String    dept    = payload.getOrDefault("department", "");
    String    keyword = payload.getOrDefault("keyword", "");

    loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
    String markedBy = sessionUser != null ? sessionUser.getName() : "HR Admin";

    List<UserEntity> employees = fetchFilteredEmployees(keyword, dept);
    int saved = 0;
    for (UserEntity emp : employees) {
        AttendanceEntity rec = attendanceRepo
            .findByEmployeeIdAndDate(emp.getId(), date)
            .orElse(new AttendanceEntity());
        rec.setEmployeeId(emp.getId());
        rec.setDate(date);
        rec.setStatus(status);
        rec.setMarkedBy(markedBy);
        attendanceRepo.save(rec);
        saved++;
    }
    Map<String, Object> result = new HashMap<>();
    result.put("success", true);
    result.put("saved",   saved);
    return ResponseEntity.ok(result);
}

// ═══════════════════════════════════════════════════════════════════════
//  HISTORY  GET /attendance/history/{id}  (AJAX — called by openHistoryModal())
// ═══════════════════════════════════════════════════════════════════════
@GetMapping("/attendance/history/{id}")
@ResponseBody
public ResponseEntity<List<Map<String, Object>>> getHistory(@PathVariable Long id) {
    List<AttendanceEntity> records =
            attendanceRepo.findByEmployeeIdOrderByDateDesc(id);

    List<Map<String, Object>> result = new ArrayList<>();
    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy");

    for (AttendanceEntity rec : records) {
        Map<String, Object> map = new HashMap<>();
        map.put("date",     rec.getDate().format(fmt));
        map.put("status",   rec.getStatus());
        map.put("markedBy", rec.getMarkedBy() != null ? rec.getMarkedBy() : "HR Admin");
        result.add(map);
    }
    return ResponseEntity.ok(result);
}

// ═══════════════════════════════════════════════════════════════════════
//  DOWNLOAD — PDF   GET /attendance/download/pdf
@GetMapping("/attendance/download/pdf")
public void downloadPdf(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue = "") String department,
        @RequestParam(defaultValue = "") String status,
        HttpServletResponse response) throws Exception {

    LocalDate targetDate = (date != null) ? date : LocalDate.now();
    List<AttendanceRecord> records = buildRecords(
            fetchFilteredEmployees("", department), targetDate, status);

    response.setContentType("application/pdf");
    response.setHeader("Content-Disposition",
            "attachment; filename=attendance_" + targetDate + ".pdf");

    PdfWriter   writer = new PdfWriter(response.getOutputStream());
    PdfDocument pdf    = new PdfDocument(writer);
    pdf.setDefaultPageSize(PageSize.A4.rotate());
    Document doc = new Document(pdf);
    doc.setMargins(30, 36, 30, 36);

    // ── Brand Colors ───────────────────────────────────────────────
    DeviceRgb navyDark    = new DeviceRgb(15,  23,  42);
    DeviceRgb navyMid     = new DeviceRgb(30,  41,  59);
    DeviceRgb accentGreen = new DeviceRgb(34, 197,  94);
    DeviceRgb accentRed   = new DeviceRgb(239,  68,  68);
    DeviceRgb accentBlue  = new DeviceRgb(96,  165, 250);
    DeviceRgb accentAmber = new DeviceRgb(251, 191,  36);
    DeviceRgb accentPurple= new DeviceRgb(167, 139, 250);
    DeviceRgb white       = new DeviceRgb(255, 255, 255);
    DeviceRgb lightGrey   = new DeviceRgb(241, 245, 249);
    DeviceRgb mutedText   = new DeviceRgb(148, 163, 184);

    PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
    PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy");

    // ── HEADER BAND ────────────────────────────────────────────────
    Table headerBand = new Table(UnitValue.createPercentArray(new float[]{1}))
            .useAllAvailableWidth()
            .setMarginBottom(0);

    Cell headerCell = new Cell()
            .setBorder(Border.NO_BORDER)
            .setPadding(18)
            .setBackgroundColor(navyDark);

    headerCell.add(new Paragraph("PROWESSTICS")
            .setFont(bold).setFontSize(22)
            .setFontColor(accentGreen).setMarginBottom(2));

    headerCell.add(new Paragraph("Attendance Report  —  " + targetDate.format(fmt))
            .setFont(regular).setFontSize(12)
            .setFontColor(white).setMarginBottom(0));

    headerCell.add(new Paragraph(
            "Department: " + (department.isEmpty() ? "All" : department)
            + "   |   Status Filter: " + (status.isEmpty() ? "All" : status)
            + "   |   Generated: " + java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")))
            .setFont(regular).setFontSize(9)
            .setFontColor(mutedText).setMarginTop(4));

    headerBand.addCell(headerCell);
    doc.add(headerBand);

    // ── Green accent rule ──────────────────────────────────────────
    doc.add(new LineSeparator(new SolidLine(3f))
            .setStrokeColor(accentGreen)
            .setMarginBottom(14));

    // ── Attendance summary stats ───────────────────────────────────
    // Count across ALL records for the day (re-fetch without status filter for accurate totals)
    List<AttendanceRecord> allRecordsForDay = buildRecords(
            fetchFilteredEmployees("", department), targetDate, "");

    long presentCount  = countByStatus(allRecordsForDay, PRESENT);
    long absentCount   = countByStatus(allRecordsForDay, ABSENT);
    long halfdayCount  = countByStatus(allRecordsForDay, HALF_DAY);
    long leaveCount    = countByStatus(allRecordsForDay, LEAVE);

    Table statsRow = new Table(UnitValue.createPercentArray(new float[]{1,1,1,1}))
            .useAllAvailableWidth()
            .setMarginBottom(16);

    Object[][] stats = {
        {"Present",  String.valueOf(presentCount),  accentGreen},
        {"Absent",   String.valueOf(absentCount),   accentRed},
        {"Half Day", String.valueOf(halfdayCount),  accentAmber},
        {"On Leave", String.valueOf(leaveCount),    accentPurple}
    };

    for (Object[] s : stats) {
        Cell sc = new Cell()
                .setBackgroundColor(navyMid)
                .setBorder(Border.NO_BORDER)
                .setPadding(10).setMargin(3);
        sc.add(new Paragraph((String) s[0])
                .setFont(regular).setFontSize(8).setFontColor(mutedText));
        sc.add(new Paragraph((String) s[1])
                .setFont(bold).setFontSize(20)
                .setFontColor((DeviceRgb) s[2]));
        statsRow.addCell(sc);
    }
    doc.add(statsRow);

    // ── DATA TABLE ─────────────────────────────────────────────────
    Table table = new Table(UnitValue.createPercentArray(
            new float[]{4, 18, 14, 15, 12, 10}))
            .useAllAvailableWidth();

    String[] headers = {"ID","Name","Department","Designation","Date","Status"};
    for (String h : headers) {
        table.addHeaderCell(
            new Cell()
                .setBackgroundColor(navyDark)
                .setBorderBottom(new SolidBorder(accentGreen, 2))
                .setBorderTop(Border.NO_BORDER)
                .setBorderLeft(Border.NO_BORDER)
                .setBorderRight(Border.NO_BORDER)
                .setPaddingTop(8).setPaddingBottom(8)
                .setPaddingLeft(6).setPaddingRight(6)
                .add(new Paragraph(h)
                        .setFont(bold).setFontSize(8).setFontColor(white))
        );
    }

    boolean alt = false;
    for (AttendanceRecord r : records) {
        DeviceRgb rowBg = alt ? lightGrey : white;
        alt = !alt;

        // Status badge color
        DeviceRgb statusColor;
        switch (r.getStatus().toUpperCase()) {
            case "PRESENT"  -> statusColor = accentGreen;
            case "ABSENT"   -> statusColor = accentRed;
            case "HALF_DAY" -> statusColor = accentAmber;
            case "LEAVE"    -> statusColor = accentPurple;
            default         -> statusColor = mutedText;
        }

        Object[][] cells = {
            {String.valueOf(r.getEmployeeId()),  navyMid,     false},
            {r.getEmployeeName(),                navyMid,     false},
            {r.getDepartment(),                  navyMid,     false},
            {r.getDesignation(),                 navyMid,     false},
            {r.getDate().format(fmt),            navyMid,     false},
            {r.getStatus(),                      statusColor, true }
        };

        for (Object[] c : cells) {
            table.addCell(
                new Cell()
                    .setBackgroundColor(rowBg)
                    .setBorder(Border.NO_BORDER)
                    .setBorderBottom(new SolidBorder(new DeviceRgb(226,232,240), 0.5f))
                    .setPaddingTop(7).setPaddingBottom(7)
                    .setPaddingLeft(6).setPaddingRight(6)
                    .add(new Paragraph((String) c[0])
                            .setFont((Boolean) c[2] ? bold : regular)
                            .setFontSize(8)
                            .setFontColor((DeviceRgb) c[1]))
            );
        }
    }
    doc.add(table);

    // ── Record count note ──────────────────────────────────────────
    doc.add(new Paragraph("Showing " + records.size() + " record(s)")
            .setFont(regular).setFontSize(9)
            .setFontColor(mutedText)
            .setTextAlignment(TextAlignment.RIGHT)
            .setMarginTop(8));

    // ── FOOTER ─────────────────────────────────────────────────────
    doc.add(new LineSeparator(new SolidLine(1f))
            .setStrokeColor(mutedText).setMarginTop(10));
    doc.add(new Paragraph("Prowesstics HR Management  •  Attendance  •  Confidential")
            .setFont(regular).setFontSize(8)
            .setFontColor(mutedText)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(6));

    doc.close();
}

// ═══════════════════════════════════════════════════════════════════════
//  DOWNLOAD — EXCEL   GET /attendance/download/excel
// ═══════════════════════════════════════════════════════════════════════
@GetMapping("/attendance/download/excel")
public void downloadExcel(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue = "") String department,
        @RequestParam(defaultValue = "") String status,
        HttpServletResponse response) throws Exception {

    LocalDate targetDate = (date != null) ? date : LocalDate.now();
    List<AttendanceRecord> records = buildRecords(
            fetchFilteredEmployees("", department), targetDate, status);

    response.setContentType("application/octet-stream");
    response.setHeader("Content-Disposition",
            "attachment; filename=attendance_" + targetDate + ".xlsx");

    try (XSSFWorkbook wb = new XSSFWorkbook()) {
        XSSFSheet sheet = wb.createSheet("Attendance");
        String[] headers = {"ID","Name","Department","Designation","Date","Status","Marked By"};
        Row hRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++)
            hRow.createCell(i).setCellValue(headers[i]);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy");
        int rowNum = 1;
        for (AttendanceRecord r : records) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(r.getEmployeeId());
            row.createCell(1).setCellValue(r.getEmployeeName());
            row.createCell(2).setCellValue(r.getDepartment());
            row.createCell(3).setCellValue(r.getDesignation());
            row.createCell(4).setCellValue(r.getDate().format(fmt));
            row.createCell(5).setCellValue(r.getStatus());
            row.createCell(6).setCellValue(r.getMarkedBy() != null ? r.getMarkedBy() : "—");
        }
        for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
        wb.write(response.getOutputStream());
    }
}

// ═══════════════════════════════════════════════════════════════════════
//  DOWNLOAD — WORD   GET /attendance/download/word
// ═══════════════════════════════════════════════════════════════════════
@GetMapping("/attendance/download/word")
public void downloadWord(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue = "") String department,
        @RequestParam(defaultValue = "") String status,
        HttpServletResponse response) throws Exception {

    LocalDate targetDate = (date != null) ? date : LocalDate.now();
    List<AttendanceRecord> records = buildRecords(
            fetchFilteredEmployees("", department), targetDate, status);

    response.setContentType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    response.setHeader("Content-Disposition",
            "attachment; filename=attendance_" + targetDate + ".docx");

    try (XWPFDocument doc = new XWPFDocument()) {
        XWPFParagraph titlePara = doc.createParagraph();
        XWPFRun titleRun = titlePara.createRun();
        titleRun.setText("Attendance Report — " + targetDate);
        titleRun.setBold(true);
        titleRun.setFontSize(18);

        XWPFParagraph subPara = doc.createParagraph();
        XWPFRun subRun = subPara.createRun();
        subRun.setText("Department: " + (department.isEmpty() ? "All" : department)
                + "   |   Status: " + (status.isEmpty() ? "All" : status));
        subRun.setFontSize(10);

        doc.createParagraph(); // spacer

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy");
        // Header row
        XWPFParagraph hdr = doc.createParagraph();
        XWPFRun hdrRun = hdr.createRun();
        hdrRun.setBold(true);
        hdrRun.setText(String.format("%-6s %-25s %-20s %-20s %-14s %s",
                "ID","Name","Department","Designation","Date","Status"));
        hdrRun.setFontFamily("Courier New");

        // Data rows
        for (AttendanceRecord r : records) {
            XWPFParagraph p = doc.createParagraph();
            XWPFRun run = p.createRun();
            run.setText(String.format("%-6d %-25s %-20s %-20s %-14s %s",
                    r.getEmployeeId(),
                    r.getEmployeeName(),
                    r.getDepartment(),
                    r.getDesignation(),
                    r.getDate().format(fmt),
                    r.getStatus()));
            run.setFontFamily("Courier New");
            run.setFontSize(10);
        }
        doc.write(response.getOutputStream());
    }
}

// ═══════════════════════════════════════════════════════════════════════
//  PRIVATE HELPERS
// ═══════════════════════════════════════════════════════════════════════

/**
 * Fetches employees filtered by keyword and/or department.
 */
private List<UserEntity> fetchFilteredEmployees(String keyword, String department) {
    List<UserEntity> employees;

    if (keyword != null && !keyword.trim().isEmpty()) {
        // Use the existing searchEmployees query (returns Page — get all by passing a large page)
        Pageable all = PageRequest.of(0, Integer.MAX_VALUE);
        employees = repo.searchEmployees(keyword.trim(), all).getContent();
    } else {
        employees = repo.findAll();
    }

    // Secondary filter by department
    if (department != null && !department.trim().isEmpty()) {
        String dept = department.trim();
        employees = employees.stream()
                .filter(e -> dept.equalsIgnoreCase(e.getDepartment()))
                .toList();
    }
    return employees;
}

/**
 * Builds AttendanceRecord list for the given employees + date,
 * then optionally filters by status.
 */
private List<AttendanceRecord> buildRecords(
        List<UserEntity> employees,
        LocalDate date,
        String statusFilter) {

    List<AttendanceRecord> records = new ArrayList<>();
    for (UserEntity emp : employees) {
        AttendanceEntity att = attendanceRepo
                .findByEmployeeIdAndDate(emp.getId(), date)
                .orElse(null);
        AttendanceRecord rec = new AttendanceRecord(emp, att, date);

        // Apply status filter when provided
        if (statusFilter == null || statusFilter.isBlank()
                || rec.getStatus().equalsIgnoreCase(statusFilter)) {
            records.add(rec);
        }
    }
    return records;
}

/** Counts records matching a given status string. */
private long countByStatus(List<AttendanceRecord> records, String status) {
    return records.stream()
            .filter(r -> status.equalsIgnoreCase(r.getStatus()))
            .count();
}

/////

// ── PAYROLL PAGE  GET /salary ──────────────────────────────────
@GetMapping("/salary")
public String salaryPage(@RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "") String keyword,
                         HttpSession session,
                         Model model) {

    loginEntity sessionUser =
            (loginEntity) session.getAttribute("loggedInUser");

    if (sessionUser == null)
        return "redirect:/login";

    // PRIME users only
    if (!"PRIME".equalsIgnoreCase(sessionUser.getPlan())) {
        return "redirect:/upgrade";
    }

    model.addAttribute("sessionUser", sessionUser);

    Pageable pageable = PageRequest.of(page, 10);

    Page<UserEntity> empPage =
            (keyword != null && !keyword.trim().isEmpty())
            ? repo.searchEmployees(keyword.trim(), pageable)
            : repo.findAll(pageable);

    List<UserEntity> all = repo.findAll();

    long totalPayroll =
            all.stream().mapToLong(e -> (long) e.getSalary()).sum();

    long avgSalary =
            all.isEmpty() ? 0 : totalPayroll / all.size();

    long pfCount =
            all.stream()
               .filter(e -> e.getPfNumber() != null &&
                       !e.getPfNumber().isBlank())
               .count();

    long bankLinkedCount =
            all.stream()
               .filter(e -> e.getBankAccount() != null &&
                       !e.getBankAccount().isBlank())
               .count();

    model.addAttribute("students", empPage.getContent());
    model.addAttribute("currentPage", page);
    model.addAttribute("totalPages", empPage.getTotalPages());
    model.addAttribute("totalItems", empPage.getTotalElements());
    model.addAttribute("totalEmployees", empPage.getTotalElements());
    model.addAttribute("keyword", keyword);
    model.addAttribute("totalPayroll", totalPayroll);
    model.addAttribute("avgSalary", avgSalary);
    model.addAttribute("pfCount", pfCount);
    model.addAttribute("bankLinkedCount", bankLinkedCount);

    return "salary";
}
// ── UPDATE PAYROLL  POST /salary/update ───────────────────────
@PostMapping("/salary/update")
public String updatePayroll(@RequestParam Long id,
                            @RequestParam double salary,
                            @RequestParam(required = false) String bankAccount,
                            @RequestParam(required = false) String pfNumber) {
    repo.findById(id).ifPresent(emp -> {
        emp.setSalary(salary);
        if (bankAccount != null) emp.setBankAccount(bankAccount.trim());
        if (pfNumber    != null) emp.setPfNumber(pfNumber.trim());
        repo.save(emp);
    });
    return "redirect:/salary";
}

// ── DOWNLOAD PAYROLL EXCEL  GET /salary/download/excel ────────
@GetMapping("/salary/download/excel")
public void downloadPayrollExcel(HttpServletResponse response) throws Exception {
    response.setContentType("application/octet-stream");
    response.setHeader("Content-Disposition", "attachment; filename=payroll.xlsx");
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
        XSSFSheet sheet = wb.createSheet("Payroll");
        String[] headers = {"ID","Name","Department","Designation","Gross Salary",
                             "PF Deduction (12%)","Net Salary","Bank Account","PF Number","Status"};
        Row hRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) hRow.createCell(i).setCellValue(headers[i]);
        int r = 1;
        for (UserEntity e : repo.findAll()) {
            double gross = e.getSalary();
            double pf    = gross * 0.12;
            double net   = gross - pf;
            Row row = sheet.createRow(r++);
            row.createCell(0).setCellValue(e.getId());
            row.createCell(1).setCellValue(e.getName());
            row.createCell(2).setCellValue(e.getDepartment());
            row.createCell(3).setCellValue(e.getDesignation());
            row.createCell(4).setCellValue(gross);
            row.createCell(5).setCellValue(Math.round(pf));
            row.createCell(6).setCellValue(Math.round(net));
            row.createCell(7).setCellValue(e.getBankAccount() != null ? e.getBankAccount() : "");
            row.createCell(8).setCellValue(e.getPfNumber()    != null ? e.getPfNumber()    : "");
            row.createCell(9).setCellValue(e.isActive() ? "Active" : "Inactive");
        }
        for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
        wb.write(response.getOutputStream());
    }
}

// ── DOWNLOAD PAYROLL PDF  GET /salary/download/pdf ────────────
@GetMapping("/salary/download/pdf")
public void downloadPayrollPdf(HttpServletResponse response) throws Exception {

    response.setContentType("application/pdf");
    response.setHeader("Content-Disposition", "attachment; filename=payroll.pdf");

    PdfWriter   writer = new PdfWriter(response.getOutputStream());
    PdfDocument pdf    = new PdfDocument(writer);
    pdf.setDefaultPageSize(PageSize.A4.rotate());
    Document doc = new Document(pdf);
    doc.setMargins(30, 36, 30, 36);

    // ── Brand Colors ───────────────────────────────────────────────
    DeviceRgb navyDark    = new DeviceRgb(15,  23,  42);
    DeviceRgb navyMid     = new DeviceRgb(30,  41,  59);
    DeviceRgb accentGreen = new DeviceRgb(34, 197,  94);
    DeviceRgb accentRed   = new DeviceRgb(239,  68,  68);
    DeviceRgb accentBlue  = new DeviceRgb(96,  165, 250);
    DeviceRgb white       = new DeviceRgb(255, 255, 255);
    DeviceRgb lightGrey   = new DeviceRgb(241, 245, 249);
    DeviceRgb mutedText   = new DeviceRgb(148, 163, 184);

    PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
    PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

    // ── HEADER BAND ────────────────────────────────────────────────
    Table headerBand = new Table(UnitValue.createPercentArray(new float[]{1}))
            .useAllAvailableWidth()
            .setMarginBottom(0);

    Cell headerCell = new Cell()
            .setBorder(Border.NO_BORDER)
            .setPadding(18)
            .setBackgroundColor(navyDark);

    headerCell.add(new Paragraph("PROWESSTICS")
            .setFont(bold).setFontSize(22)
            .setFontColor(accentGreen).setMarginBottom(2));

    headerCell.add(new Paragraph("Payroll Report")
            .setFont(regular).setFontSize(12)
            .setFontColor(white).setMarginBottom(0));

    headerCell.add(new Paragraph(
            "Generated: " + java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")))
            .setFont(regular).setFontSize(9)
            .setFontColor(mutedText).setMarginTop(4));

    headerBand.addCell(headerCell);
    doc.add(headerBand);

    // ── Green accent rule ──────────────────────────────────────────
    doc.add(new LineSeparator(new SolidLine(3f))
            .setStrokeColor(accentGreen)
            .setMarginBottom(14));

    // ── Payroll summary stats ──────────────────────────────────────
    List<UserEntity> all = repo.findAll();

    long   totalEmployees = all.size();
    double totalGross     = all.stream().mapToDouble(UserEntity::getSalary).sum();
    double totalPf        = totalGross * 0.12;
    double totalNet       = totalGross - totalPf;
    double avgNet         = totalEmployees == 0 ? 0 : totalNet / totalEmployees;

    Table statsRow = new Table(UnitValue.createPercentArray(new float[]{1,1,1,1}))
            .useAllAvailableWidth()
            .setMarginBottom(16);

    Object[][] stats = {
        {"Employees",  String.valueOf(totalEmployees),            white},
        {"Total Gross","₹" + String.format("%,.0f", totalGross), accentGreen},
        {"Total PF",   "₹" + String.format("%,.0f", totalPf),   accentRed},
        {"Total Net",  "₹" + String.format("%,.0f", totalNet),   accentBlue}
    };

    for (Object[] s : stats) {
        Cell sc = new Cell()
                .setBackgroundColor(navyMid)
                .setBorder(Border.NO_BORDER)
                .setPadding(10).setMargin(3);
        sc.add(new Paragraph((String) s[0])
                .setFont(regular).setFontSize(8).setFontColor(mutedText));
        sc.add(new Paragraph((String) s[1])
                .setFont(bold).setFontSize(16)
                .setFontColor((DeviceRgb) s[2]));
        statsRow.addCell(sc);
    }
    doc.add(statsRow);

    // ── DATA TABLE ─────────────────────────────────────────────────
    Table table = new Table(UnitValue.createPercentArray(
            new float[]{4, 16, 14, 14, 14, 11, 13}))
            .useAllAvailableWidth();

    String[] headers = {"ID","Name","Department","Designation","Gross Salary","PF (12%)","Net Pay"};
    for (String h : headers) {
        table.addHeaderCell(
            new Cell()
                .setBackgroundColor(navyDark)
                .setBorderBottom(new SolidBorder(accentGreen, 2))
                .setBorderTop(Border.NO_BORDER)
                .setBorderLeft(Border.NO_BORDER)
                .setBorderRight(Border.NO_BORDER)
                .setPaddingTop(8).setPaddingBottom(8)
                .setPaddingLeft(6).setPaddingRight(6)
                .add(new Paragraph(h)
                        .setFont(bold).setFontSize(8).setFontColor(white))
        );
    }

    boolean alt = false;
    for (UserEntity e : all) {
        DeviceRgb rowBg = alt ? lightGrey : white;
        alt = !alt;

        double gross = e.getSalary();
        double pf    = gross * 0.12;
        double net   = gross - pf;

        Object[][] cells = {
            {String.valueOf(e.getId()),                              navyMid,    false},
            {e.getName()        != null ? e.getName()        : "",  navyMid,    false},
            {e.getDepartment()  != null ? e.getDepartment()  : "",  navyMid,    false},
            {e.getDesignation() != null ? e.getDesignation() : "",  navyMid,    false},
            {"₹" + String.format("%,.0f", gross),                   navyMid,    false},
            {"₹" + String.format("%,.0f", pf),                      accentRed,  true },
            {"₹" + String.format("%,.0f", net),                     accentBlue, true }
        };

        for (Object[] c : cells) {
            table.addCell(
                new Cell()
                    .setBackgroundColor(rowBg)
                    .setBorder(Border.NO_BORDER)
                    .setBorderBottom(new SolidBorder(new DeviceRgb(226,232,240), 0.5f))
                    .setPaddingTop(7).setPaddingBottom(7)
                    .setPaddingLeft(6).setPaddingRight(6)
                    .add(new Paragraph((String) c[0])
                            .setFont((Boolean) c[2] ? bold : regular)
                            .setFontSize(8)
                            .setFontColor((DeviceRgb) c[1]))
            );
        }
    }
    doc.add(table);

    // ── Avg net pay note ───────────────────────────────────────────
    doc.add(new Paragraph(
            "Average Net Pay per Employee: ₹" + String.format("%,.0f", avgNet))
            .setFont(regular).setFontSize(9)
            .setFontColor(mutedText)
            .setTextAlignment(TextAlignment.RIGHT)
            .setMarginTop(8));

    // ── FOOTER ─────────────────────────────────────────────────────
    doc.add(new LineSeparator(new SolidLine(1f))
            .setStrokeColor(mutedText).setMarginTop(10));
    doc.add(new Paragraph("Prowesstics HR Management  •  Payroll  •  Confidential")
            .setFont(regular).setFontSize(8)
            .setFontColor(mutedText)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(6));

    doc.close();
}
     //  --re controller
@GetMapping("/recruitment")
public String recruitmentPage(@RequestParam(defaultValue = "") String keyword,
                              HttpSession session,
                              Model model) {
    loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
    if (sessionUser == null) return "redirect:/login";

    // Plan check — DIGITAL and PRIME only
    String plan = sessionUser.getPlan();
    if (plan == null || (!plan.equalsIgnoreCase("DIGITAL") && !plan.equalsIgnoreCase("PRIME"))) {
        return "redirect:/upgrade";
    }

    model.addAttribute("sessionUser", sessionUser);

    // Fetch data
    List<JobOpeningEntity> jobs = jobRepo.findAll();
    List<CandidateEntity> candidates = candidateRepo.findAll();
    List<InterviewEntity> interviews = interviewRepo.findAll();

    // Apply search filter if keyword provided
    if (!keyword.isEmpty()) {
        candidates = candidates.stream()
                .filter(c -> c.getCandidateName().toLowerCase().contains(keyword.toLowerCase()) ||
                            c.getEmail().toLowerCase().contains(keyword.toLowerCase()) ||
                            c.getMobile().contains(keyword) ||
                            c.getAppliedFor().toLowerCase().contains(keyword.toLowerCase()))
                .collect(Collectors.toList());
    }

    // Calculate stats
    long totalJobs = jobs.size();
    long totalApplications = candidateRepo.findAll().size();
    long shortlisted = candidateRepo.countByStatus("Shortlisted");
    long scheduled = interviews.stream()
            .filter(i -> i.getInterviewDate().isAfter(LocalDate.now()) ||
                        i.getInterviewDate().isEqual(LocalDate.now()))
            .count();
    long selected = candidateRepo.countByStatus("Selected");
    long rejected = candidateRepo.countByStatus("Rejected");

    model.addAttribute("jobOpenings",         jobs);
    model.addAttribute("candidates",          candidates);
    model.addAttribute("interviews",          interviews);
    model.addAttribute("totalJobOpenings",    totalJobs);
    model.addAttribute("totalApplications",   totalApplications);
    model.addAttribute("shortlistedCount",    shortlisted);
    model.addAttribute("scheduledInterviews", scheduled);
    model.addAttribute("selectedCount",       selected);
    model.addAttribute("rejectedCount",       rejected);
    model.addAttribute("keyword",             keyword);

    return "recruitment";
}

//payment 
@GetMapping("/subscription")
public String subscriptionPage(HttpSession session,
                               Model model) {

    loginEntity user =
            (loginEntity) session.getAttribute("loggedInUser");

    if (user == null) {
        return "redirect:/login";
    }

    model.addAttribute("keyId", keyId);

    return "subscription";
}
@PostMapping("/create-order")
@ResponseBody
public Map<String, Object> createOrder(
        @RequestParam int amount) throws Exception {

    RazorpayClient client =
            new RazorpayClient(keyId, keySecret);

    JSONObject options = new JSONObject();

    options.put("amount", amount * 100); // rupees -> paise
    options.put("currency", "INR");
    options.put("receipt",
            "receipt_" + System.currentTimeMillis());

    Order order = client.orders.create(options);

    Map<String, Object> response =
            new HashMap<>();

    response.put("id", order.get("id"));
    response.put("amount", order.get("amount"));
    response.put("currency", order.get("currency"));

    return response;
}
@PostMapping("/payment-success")
@ResponseBody
public String paymentSuccess(
        @RequestParam String razorpay_payment_id,
        @RequestParam String razorpay_order_id,
        @RequestParam String plan,
        HttpSession session) {

    loginEntity user =
            (loginEntity) session.getAttribute("loggedInUser");

    if (user == null) {
        return "LOGIN_REQUIRED";
    }

    // Save selected plan
    user.setPlan(plan);
    lrepo.save(user);

    // Save payment history
    SubscriptionEntity sub =
            new SubscriptionEntity();

    sub.setEmail(user.getEmail());
    sub.setPlan(plan);
    sub.setPaymentId(razorpay_payment_id);
    sub.setOrderId(razorpay_order_id);
    sub.setStatus("SUCCESS");

    if ("BASIC".equals(plan)) {
        sub.setAmount(499);
    } else if ("DIGITAL".equals(plan)) {
        sub.setAmount(999);
    } else if ("PRIME".equals(plan)) {
        sub.setAmount(1499);
    }

    subscriptionRepo.save(sub);

    return "SUCCESS";
}
@GetMapping("/upgrade")
public String upgrade(HttpSession session, Model model) {
    loginEntity user = (loginEntity) session.getAttribute("loggedInUser");
    if (user == null) return "redirect:/login";
    model.addAttribute("currentPlan", user.getPlan() != null ? user.getPlan() : "NONE");
    model.addAttribute("keyId", keyId);
    return "subscription";
}
/////

@GetMapping("/em")
public String showEmailForm(Model model, HttpSession session) {

    loginEntity sessionUser =
            (loginEntity) session.getAttribute("loggedInUser");

    // Login check
    if (sessionUser == null) {
        return "redirect:/login";
    }

    // Plan check - DIGITAL and PRIME only
    String plan = sessionUser.getPlan();

    if (plan == null ||
        (!plan.equalsIgnoreCase("DIGITAL")
         && !plan.equalsIgnoreCase("PRIME"))) {

        return "redirect:/upgrade";
    }

    model.addAttribute("sessionUser", sessionUser);
    model.addAttribute("emailTypes", getEmailTypes());
    model.addAttribute("templates", getEmailTemplates());

    return "email";
}

// Handle email sending with validation
@PostMapping("/send")
public String sendEmail(
        @RequestParam String recipientEmail,
        @RequestParam String emailType,
        @RequestParam String subject,
        @RequestParam String message,
        Model model,
        HttpSession session) {

    loginEntity sessionUser = (loginEntity) session.getAttribute("loggedInUser");
    model.addAttribute("sessionUser", sessionUser);

    try {
        if (!isValidEmail(recipientEmail)) {
            model.addAttribute("errorMsg", "Invalid email address format");
            model.addAttribute("recipientEmail", recipientEmail);
            model.addAttribute("subject", subject);
            model.addAttribute("message", message);
            model.addAttribute("emailType", emailType);
            model.addAttribute("emailTypes", getEmailTypes());
            model.addAttribute("templates", getEmailTemplates());
            return "email";
        }

        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setTo(recipientEmail);
        mailMessage.setSubject(subject);
        mailMessage.setText(message);
        mailMessage.setFrom("pugazhendhi227@gmail.com");
        mailSender.send(mailMessage);

        model.addAttribute("successMsg", "✓ Email sent successfully to " + recipientEmail + " [Type: " + emailType + "]");
        model.addAttribute("recipientEmail", "");
        model.addAttribute("subject", "");
        model.addAttribute("message", "");
        model.addAttribute("emailType", "General");

    } catch (Exception e) {
        model.addAttribute("errorMsg", "❌ Error sending email: " + e.getMessage());
        model.addAttribute("recipientEmail", recipientEmail);
        model.addAttribute("subject", subject);
        model.addAttribute("message", message);
        model.addAttribute("emailType", emailType);
    }

    model.addAttribute("emailTypes", getEmailTypes());
    model.addAttribute("templates", getEmailTemplates());
    return "email";
}

// Get automatic subject based on email type and context
@GetMapping("/api/subject")
@ResponseBody
public SubjectResponse getAutoSubject(@RequestParam String emailType) {
    String subject = generateSubject(emailType);
    return new SubjectResponse(subject);
}

// Generate subject based on email type
private String generateSubject(String emailType) {
    String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));
    
    switch(emailType.toLowerCase()) {
        case "welcome":
            return "Welcome to Prowesstics HR Portal!";
        case "payroll":
            return "Your Payslip for " + date + " is Ready";
        case "attendance":
            return "Attendance Alert — Action Required [" + date + "]";
        case "leave":
            return "Leave Request Update — " + date;
        case "security":
            return "Security Alert — Account Access Notification";
        case "birthday":
            return "🎂 Happy Birthday from Prowesstics!";
        case "announcement":
            return "📢 Important Company Announcement";
        case "performance":
            return "Performance Review Notification — " + date;
        case "training":
            return "New Training Program Available";
        case "policy":
            return "Important Policy Update — Please Review";
        case "benefits":
            return "Employee Benefits Update";
        case "survey":
            return "Your Feedback is Important — Feedback Survey";
        case "event":
            return "You're Invited: Company Event";
        default:
            return "Message from Prowesstics HR";
    }
}

// Get email template body based on type
private String getTemplateBody(String emailType) {
    String userName = "{name}"; // Placeholder
    
    switch(emailType.toLowerCase()) {
        case "welcome":
            return "Dear " + userName + ",\n\n" +
                   "Welcome to Prowesstics! We're thrilled to have you join our team.\n\n" +
                   "Your HR portal access has been activated. You can now:\n" +
                   "• View your attendance records\n" +
                   "• Download payslips\n" +
                   "• Apply for leave\n" +
                   "• Access company policies\n\n" +
                   "If you need any assistance, contact HR.\n\n" +
                   "Best regards,\nProwesstics HR Team";
                   
        case "payroll":
            return "Dear " + userName + ",\n\n" +
                   "Your salary for this month has been processed and credited to your account.\n\n" +
                   "Please log in to the HR portal to view and download your detailed payslip.\n" +
                   "For any discrepancies, contact HR within 3 working days.\n\n" +
                   "Best regards,\nProwesstics Payroll Team";
                   
        case "attendance":
            return "Dear " + userName + ",\n\n" +
                   "This is a reminder that your attendance has not been marked for today.\n\n" +
                   "Please mark your attendance in the portal or contact HR if this is an error.\n" +
                   "Consistent attendance is important for payroll accuracy.\n\n" +
                   "Best regards,\nProwesstics HR Team";
                   
        case "leave":
            return "Dear " + userName + ",\n\n" +
                   "Your leave request has been received and is under review.\n\n" +
                   "Status: Pending Approval\n" +
                   "You will receive a notification once it's been processed.\n\n" +
                   "Best regards,\nProwesstics HR Team";
                   
        case "birthday":
            return "Dear " + userName + ",\n\n" +
                   "🎉 Wishing you a very Happy Birthday!\n\n" +
                   "Thank you for being a valued member of the Prowesstics family.\n" +
                   "Here's to another wonderful year ahead!\n\n" +
                   "Warm regards,\nProwesstics HR Team";
                   
        case "announcement":
            return "Dear " + userName + ",\n\n" +
                   "We have an important update to share with you.\n\n" +
                   "[Write your announcement here]\n\n" +
                   "Please read this carefully. Contact HR if you have questions.\n\n" +
                   "Best regards,\nProwesstics Management";
                   
        case "security":
            return "Dear " + userName + ",\n\n" +
                   "For security purposes, we're notifying you of an access event.\n\n" +
                   "If this wasn't you, please contact HR immediately.\n" +
                   "Account security is our top priority.\n\n" +
                   "Best regards,\nProwesstics Security Team";
                   
        default:
            return "Dear " + userName + ",\n\n" +
                   "Write your message here.\n\n" +
                   "Best regards,\nProwesstics HR Team";
    }
}

// Validate email format
private boolean isValidEmail(String email) {
    String emailRegex = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
    return email != null && email.matches(emailRegex);
}

// Populate model with common data
private String populateModel(Model model, String view) {
    model.addAttribute("emailTypes", getEmailTypes());
    model.addAttribute("templates", getEmailTemplates());
    return view;
}

// Get list of email types
private String[] getEmailTypes() {
    return new String[]{
        "General", "Welcome", "Payroll", "Attendance", "Leave", 
        "Birthday", "Announcement", "Security", "Performance", 
        "Training", "Policy", "Benefits", "Survey", "Event"
    };
}

// Get email templates
private java.util.Map<String, EmailTemplate> getEmailTemplates() {
    java.util.Map<String, EmailTemplate> templates = new java.util.HashMap<>();
    
    String[] types = getEmailTypes();
    for (String type : types) {
        templates.put(type.toLowerCase(), new EmailTemplate(
            generateSubject(type),
            getTemplateBody(type)
        ));
    }
    
    return templates;
}

// Response class for subject API
public static class SubjectResponse {
    public String subject;
    
    public SubjectResponse(String subject) {
        this.subject = subject;
    }
    
    public String getSubject() {
        return subject;
    }
}

// Email Template class
public static class EmailTemplate {
    public String subject;
    public String body;
    
    public EmailTemplate(String subject, String body) {
        this.subject = subject;
        this.body = body;
    }
    
    public String getSubject() { return subject; }
    public String getBody() { return body; }
}
/////
}
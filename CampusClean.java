import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Hashtable;
import java.util.PriorityQueue;
import java.util.Comparator;
import java.util.Locale;

public class CampusClean {
    private static final String FILE = "campusclean-v2-demo.ser";
    private static final Color GREEN = new Color(38, 112, 75);
    private static final Color LIGHT = new Color(232, 245, 236);

    private JFrame frame;
    private Data data;
    private User current;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CampusClean().start());
    }

    private void start() {
        data = load();
        if (data.users.size() == 0) {
            data.users.add(new User("CampusClean Administrator", "admin", "admin123", true));
            data.users.add(new User("Demo Student", "student", "1234", false));
            seed(data);
            save();
        }
        frame = new JFrame("CampusClean - Cleaner Campus, Greener Future");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1200, 750);
        frame.setMinimumSize(new Dimension(850, 550));
        frame.setLocationRelativeTo(null);
        welcome();
        frame.setVisible(true);
    }

    private Data load() {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(FILE))) {
            Data loaded = (Data) in.readObject();
            loaded.users.rebuildHashtable();
            return loaded;
        } catch (Exception e) { return new Data(); }
    }

    private void save() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(FILE))) {
            out.writeObject(data);
        } catch (IOException e) { message("Could not save data: " + e.getMessage()); }
    }

    private void welcome() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(LIGHT);
        JPanel box = new JPanel();
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createEmptyBorder(35, 50, 35, 50));
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("🌿 CampusClean");
        title.setFont(new Font("SansSerif", Font.BOLD, 32));
        title.setForeground(GREEN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel sub = new JLabel("Cleaner Campus. Greener Future.");
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(title); box.add(Box.createVerticalStrut(10)); box.add(sub);
        box.add(Box.createVerticalStrut(25));
        JButton login = button("Log In"), register = button("Create Account"), exit = button("Exit");
        login.addActionListener(e -> login());
        register.addActionListener(e -> register());
        exit.addActionListener(e -> { save(); frame.dispose(); });
        for (JButton b : new JButton[]{login, register, exit}) {
            b.setAlignmentX(Component.CENTER_ALIGNMENT); b.setMaximumSize(new Dimension(240, 42));
            box.add(Box.createVerticalStrut(10)); box.add(b);
        }
        panel.add(box); show(panel);
    }

    private void login() {
        JTextField username = new JTextField(16);
        JPasswordField password = new JPasswordField(16);
        Object[] form = {"Username:", username, "Password:", password};
        if (JOptionPane.showConfirmDialog(frame, form, "Log In", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        User found = data.users.find(username.getText().trim());
        if (found == null || !found.password.equals(new String(password.getPassword()))) {
            message("Wrong username or password."); return;
        }
        current = found;
        data.activities.push(current.username + " logged in"); save(); dashboard();
    }

    private void register() {
        JTextField fullName = new JTextField(16), username = new JTextField(16);
        JPasswordField password = new JPasswordField(16), confirm = new JPasswordField(16);
        Object[] form = {"Full name:", fullName, "Username (no spaces):", username,
                "Password (4+ characters):", password, "Confirm password:", confirm};
        if (JOptionPane.showConfirmDialog(frame, form, "Create Account", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        String name = fullName.getText().trim(), user = username.getText().trim();
        String pass = new String(password.getPassword());
        if (name.isEmpty() || user.isEmpty() || pass.isEmpty()) { message("Please fill in every field."); return; }
        if (!user.matches("[A-Za-z0-9_]+")) { message("Username must contain only letters, numbers or underscores."); return; }
        if (pass.length() < 4) { message("Password must be at least 4 characters."); return; }
        if (!pass.equals(new String(confirm.getPassword()))) { message("Passwords do not match."); return; }
        if (data.users.find(user) != null) { message("Username already exists."); return; }
        data.users.add(new User(name, user, pass, false));
        data.activities.push("New account registered: " + user); save();
        message("Account created. You can now log in.");
    }

    static final String REVIEW="Awaiting Verification", REJECTED="Needs Revision";
    static void seed(Data d) {
        String[] names={"Miguel Santos","Angela Reyes","Sofia Garcia","Daniel Cruz","Andrea Flores","Joshua Mendoza","Nicole Ramos","Gabriel Torres","Isabella Lopez","Mark Villanueva"};
        int[] counts={10,9,8,7,6,5,4,3,2,1};
        for(int i=0;i<names.length;i++) {
            String username="sample"+(i+1);
            if(d.users.find(username)!=null) continue;
            User u=new User(names[i],username,"demo123",false); u.demo=true; d.users.add(u);
            for(int j=0;j<counts[i];j++) {
                Report r=new Report(d.nextId++,"Sample cleanup "+(j+1),"Classroom","Fictional demonstration record",username);
                r.demo=true; r.status="Resolved"; r.reward=25; r.feedback="Simulated approval; no real photo evidence"; d.reports.enqueue(r); u.points+=r.reward;
            }
        }
        d.activities.push("Fictional demonstration records initialized");
    }
    private void dashboard() {
        if(current.admin){admin();return;}
        int total=0, approved=0, review=0;
        for(Report r:data.reports.toArray()) if(r.reporter.equals(current.username)){total++;if(r.status.equals("Resolved"))approved++;if(r.status.equals(REVIEW))review++;}
        JPanel p=page("Student Dashboard","Welcome, "+current.fullName+" | Demonstration system");
        JPanel cards=new JPanel(new GridLayout(2,2,12,12));
        cards.add(stat("VERIFIED POINTS",current.points));cards.add(stat("MY REPORTS",total));cards.add(stat("RESOLVED",approved));cards.add(stat("AWAITING REVIEW",review));
        ((JPanel)p.getComponent(0)).add(cards);
        JTextArea info=new JTextArea("Submit a before photo, then upload an after photo for safe cleanup.\nPoints are awarded only after administrator approval.\nReport unsafe conditions to school staff.\n\nYour award: "+(current.award==null?"None yet":current.award));info.setEditable(false);p.add(info,BorderLayout.CENTER);showWithMenu(p);
    }
    private byte[] photo() {
        JFileChooser chooser=new JFileChooser();chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Photos (JPG, PNG)","jpg","jpeg","png"));
        if(chooser.showOpenDialog(frame)!=JFileChooser.APPROVE_OPTION)return null;
        try { File f=chooser.getSelectedFile();if(f.length()>8_000_000)throw new IOException("Maximum 8 MB");
            byte[] bytes=java.nio.file.Files.readAllBytes(f.toPath());if(javax.imageio.ImageIO.read(new ByteArrayInputStream(bytes))==null)throw new IOException("Invalid image");return bytes;
        }catch(IOException ex){message(ex.getMessage());return null;}
    }
    private JLabel preview(byte[] bytes,String label) {
        JLabel l=new JLabel(label,SwingConstants.CENTER);l.setVerticalTextPosition(SwingConstants.BOTTOM);l.setHorizontalTextPosition(SwingConstants.CENTER);
        if(bytes!=null){ImageIcon icon=new ImageIcon(bytes);int w=icon.getIconWidth(),h=icon.getIconHeight();if(w>0&&h>0){double scale=Math.min(320.0/w,240.0/h);l.setIcon(new ImageIcon(icon.getImage().getScaledInstance(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),Image.SCALE_SMOOTH)));}}return l;
    }
    private void details(Report r) {
        JPanel photos=new JPanel(new GridLayout(1,2,10,10));photos.add(preview(r.before,"Before"));photos.add(preview(r.after,"After"));
        JTextArea text=new JTextArea(r.issue+" | "+r.location+"\n"+r.details+"\nStatus: "+r.status+"\nFeedback: "+r.feedback+(r.demo?"\nDEMO: simulated record, not real evidence":""));text.setEditable(false);text.setLineWrap(true);text.setWrapStyleWord(true);text.setRows(5);text.setColumns(45);
        JOptionPane.showMessageDialog(frame,new Object[]{new JScrollPane(text),photos},"Report #"+r.id,JOptionPane.PLAIN_MESSAGE);
    }
    static boolean approve(Data d,User actor,Report r,String feedback) {
        if(actor==null||!actor.admin||r.demo||!REVIEW.equals(r.status)||r.before==null||r.after==null||Arrays.equals(r.before,r.after)||feedback.trim().isEmpty())return false;
        User owner=d.users.find(r.reporter);if(owner==null||owner.admin)return false;
        r.status="Resolved";r.feedback=feedback;r.reward=r.maintenance?0:25;owner.points+=r.reward;d.activities.push("Approved report #"+r.id);return true;
    }
    private void reports() {
        JPanel p=page(current.admin?"Report Management":"My Reports","Select a report to view evidence or update its progress.");
        DefaultTableModel m=new DefaultTableModel(new String[]{"ID","Issue","Location","Status","Reporter","Type","Points"},0){public boolean isCellEditable(int r,int c){return false;}};
        for(Report r:data.reports.toArray())if(current.admin||r.reporter.equals(current.username))m.addRow(new Object[]{r.id,r.issue,r.location,r.status,r.reporter,r.demo?"DEMO":r.maintenance?"Staff":"Cleanup",r.reward});
        JTable table=new JTable(m);table.setRowHeight(27);p.add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new GridLayout(0,3,8,8));
        java.util.function.Supplier<Report> selected=()->{int row=table.getSelectedRow();if(row<0){message("Select a report first.");return null;}return data.reports.byId((int)m.getValueAt(row,0));};
        action(actions,"View Evidence",()->{Report r=selected.get();if(r!=null)details(r);});
        if(!current.admin){
            action(actions,"Submit Report",this::createReport);
            action(actions,"Upload After Photo",()->{Report r=selected.get();if(r==null)return;if(r.demo||r.maintenance||!(r.status.equals("Pending")||r.status.equals("In Progress")||r.status.equals(REJECTED))){message("This report cannot accept student evidence.");return;}byte[] b=photo();if(b==null)return;if(Arrays.equals(b,r.before)){message("Use a different after photo.");return;}r.after=b;r.status=REVIEW;data.activities.push("Evidence submitted #"+r.id);save();reports();});
        }else{
            action(actions,"Next Unresolved Report",()->{Report r=data.reports.nextUnresolved();if(r==null){message("No reports awaiting action.");return;}for(int i=0;i<m.getRowCount();i++)if((int)m.getValueAt(i,0)==r.id){table.setRowSelectionInterval(i,i);table.scrollRectToVisible(table.getCellRect(i,0,true));break;}});
            action(actions,"Mark In Progress",()->{Report r=selected.get();if(r!=null&&!r.demo&&r.status.equals("Pending")){r.status="In Progress";save();reports();}});
            action(actions,"Staff After Photo",()->{Report r=selected.get();if(r==null||!r.maintenance||r.demo||r.status.equals("Resolved"))return;byte[] b=photo();if(b==null)return;if(Arrays.equals(b,r.before)){message("Use different evidence.");return;}r.after=b;r.status=REVIEW;save();reports();});
            action(actions,"Approve Evidence",()->{Report r=selected.get();if(r==null)return;details(r);String note=JOptionPane.showInputDialog(frame,"Describe the verified action taken:");if(note==null)return;if(!approve(data,current,r,note)){message("Approval requires pending verification, two different photos and remarks.");return;}save();reports();});
            action(actions,"Reject / Request Revision",()->{Report r=selected.get();if(r==null||r.demo||!REVIEW.equals(r.status))return;String note=JOptionPane.showInputDialog(frame,"Reason for revision:");if(note==null||note.trim().isEmpty())return;r.feedback=note;r.status=REJECTED;r.after=null;data.activities.push("Revision requested #"+r.id);save();reports();});
        }
        p.add(actions,BorderLayout.SOUTH);showWithMenu(p);
    }
    private void action(JPanel p,String name,Runnable run){JButton b=button(name);b.addActionListener(e->run.run());p.add(b);}
    private void createReport() {
        if(current.admin)return;
        JTextField issue=new JTextField(22),location=new JTextField(22);JTextArea detail=new JTextArea(3,22);
        JCheckBox staff=new JCheckBox("Unsafe or maintenance issue (staff handles cleanup)");
        if(JOptionPane.showConfirmDialog(frame,new Object[]{"Issue",issue,"Location",location,"Details",new JScrollPane(detail),staff,"Only photograph safe areas; avoid people and private information."},"New Report",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        if(issue.getText().trim().isEmpty()||location.getText().trim().isEmpty()){message("Issue and location required.");return;}
        message("Choose the before photo.");byte[] before=photo();if(before==null)return;
        Report r=new Report(data.nextId++,issue.getText().trim(),location.getText().trim(),detail.getText(),current.username);r.before=before;r.maintenance=staff.isSelected();data.reports.enqueue(r);data.activities.push("Submitted report #"+r.id);save();reports();
    }

    private void campaigns() {
        JPanel page = page("Cleanliness Campaigns", "Join activities; points require approved cleanup evidence.");
        JPanel list = new JPanel(); list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        String[][] options = {{"Clean Classroom Challenge", "Keep classrooms tidy", "10"},
                {"Waste Segregation Week", "Separate recyclable and general waste", "15"},
                {"Campus Green-Up", "Help clean the school grounds", "20"}};
        for (String[] c : options) {
            JPanel row = new JPanel(new BorderLayout(10, 5)); row.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
            row.add(new JLabel("<html><b>" + c[0] + "</b><br>" + c[1] + "<br>Approved cleanup: 25 points</html>"), BorderLayout.CENTER);
            JButton join = button(current.hasJoined(c[0]) ? "Joined" : "Join Campaign");
            join.setEnabled(!current.hasJoined(c[0]));
            join.addActionListener(e -> { if (current.hasJoined(c[0])) return; current.join(c[0]);
                data.activities.push(current.username + " joined " + c[0]); save(); message("Campaign joined. Submit cleanup evidence through My Reports."); campaigns(); });
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT)); controls.add(join);
            row.add(controls, BorderLayout.EAST); row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100)); list.add(row);
        }
        page.add(new JScrollPane(list), BorderLayout.CENTER); showWithMenu(page);
    }

    static User[] ranked(Data d,boolean demo) {
        User[] a=Arrays.stream(d.users.toArray()).filter(u->!u.admin&&u.demo==demo).toArray(User[]::new);
        for(int i=0;i<a.length-1;i++)for(int j=0;j<a.length-i-1;j++)if(a[j].points<a[j+1].points){User t=a[j];a[j]=a[j+1];a[j+1]=t;}return a;
    }
    private void leaderboard(){
        JPanel p=page("Leaderboard","Verified cleanup points | Fictional sample rankings are separate.");
        JTabbedPane tabs=new JTabbedPane();
        for(boolean demo:new boolean[]{true,false}){User[] a=ranked(data,demo);DefaultTableModel m=new DefaultTableModel(new String[]{"Rank","Student","Points","Recognition"},0){public boolean isCellEditable(int r,int c){return false;}};for(int i=0;i<a.length;i++)m.addRow(new Object[]{i+1,a[i].fullName,a[i].points,i<3&&a[i].points>0?new String[]{"Gold","Silver","Bronze"}[i]:""});JTable t=new JTable(m);t.setRowHeight(32);tabs.addTab(demo?"Sample participants (DEMO)":"Actual accounts",new JScrollPane(t));}p.add(tabs,BorderLayout.CENTER);showWithMenu(p);
    }
    private void awards(){
        JPanel p=page(current.admin?"Awards & Certificates":"My Awards","Environmental Champion | Prototype recognition, not an official school award.");
        JPanel center=new JPanel(new GridLayout(0,1,8,8));
        if(current.admin){for(boolean demo:new boolean[]{true,false}){User[] a=ranked(data,demo);if(a.length==0||a[0].points==0)continue;User winner=a[0];center.add(new JLabel((demo?"DEMO: ":"Actual accounts: ")+winner.fullName+" — "+winner.points+" points"));action(center,"Issue "+(demo?"sample":"proposed")+" certificate",()->{if(JOptionPane.showConfirmDialog(frame,"Issue prototype certificate to "+winner.fullName+"?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;winner.award="Environmental Champion | "+java.time.LocalDate.now()+" | "+winner.points+" points";save();certificate(winner);});}}else{center.add(new JLabel(current.award==null?"No award issued yet.":current.award));if(current.award!=null)action(center,"View / Print Certificate",()->certificate(current));}
        p.add(center,BorderLayout.CENTER);showWithMenu(p);
    }
    private void certificate(User u){JTextArea t=new JTextArea("CAMPUSCLEAN\n\nCERTIFICATE OF RECOGNITION\n\n"+u.fullName+"\n\n"+u.award+"\n\n"+(u.demo?"FICTIONAL DEMONSTRATION":"PROPOSED AWARD — SCHOOL APPROVAL REQUIRED")+"\n\nNot an official school certificate.");t.setFont(new Font("Serif",Font.PLAIN,20));t.setEditable(false);if(JOptionPane.showConfirmDialog(frame,new JScrollPane(t),"Print certificate?",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)try{t.print();}catch(Exception e){message(e.getMessage());}}


    private void tips() {
        JPanel page = page("Clean Campus Tips", "Simple ways to help keep the campus clean.");
        JTextArea text = new JTextArea("1. Put rubbish in the correct bin.\n\n2. Separate recyclable and non-recyclable waste.\n\n3. Keep classrooms and shared spaces clean.\n\n4. Reduce single-use plastics when possible.\n\n5. Report cleanliness problems with a clear location.");
        text.setEditable(false); text.setFont(new Font("SansSerif", Font.PLAIN, 16)); text.setLineWrap(true); text.setWrapStyleWord(true);
        page.add(text, BorderLayout.CENTER); showWithMenu(page);
    }

    private void admin(){
        if(!current.admin)return;
        int students=0,pending=0,review=0,resolved=0,progress=0,rejected=0;
        for(User u:data.users.toArray())if(!u.admin&&!u.demo)students++;
        for(Report r:data.reports.toArray())if(!r.demo){switch(r.status){case "Pending":pending++;break;case "In Progress":progress++;break;case REVIEW:review++;break;case "Resolved":resolved++;break;case REJECTED:rejected++;break;}}
        JPanel p=page("Administrator Dashboard","Actual records only — sample records excluded from counters");JPanel cards=new JPanel(new GridLayout(2,3,10,10));cards.add(stat("STUDENTS",students));cards.add(stat("PENDING",pending));cards.add(stat("IN PROGRESS",progress));cards.add(stat("FOR VERIFICATION",review));cards.add(stat("RESOLVED",resolved));cards.add(stat("NEEDS REVISION",rejected));((JPanel)p.getComponent(0)).add(cards);
        JTextArea log=new JTextArea(data.activities.describe(12));log.setEditable(false);p.add(new JScrollPane(log),BorderLayout.CENTER);showWithMenu(p);
    }
    private void students(){JPanel p=page("Student Accounts","Registered participants and fictional examples");DefaultTableModel m=new DefaultTableModel(new String[]{"Name","Username","Points","Type"},0){public boolean isCellEditable(int r,int c){return false;}};for(User u:data.users.toArray())if(!u.admin)m.addRow(new Object[]{u.fullName,u.username,u.points,u.demo?"DEMO":"Actual"});p.add(new JScrollPane(new JTable(m)),BorderLayout.CENTER);showWithMenu(p);}


    private JPanel page(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(12, 15)); p.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
        JPanel head = new JPanel(); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel h = new JLabel(title); h.setFont(new Font("SansSerif", Font.BOLD, 27)); h.setForeground(GREEN);
        head.add(h); head.add(Box.createVerticalStrut(5)); head.add(new JLabel(subtitle)); p.add(head, BorderLayout.NORTH); return p;
    }

    private JPanel stat(String label, int value) {
        JPanel p = new JPanel(); p.setBackground(LIGHT); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel l = new JLabel(label), v = new JLabel(String.valueOf(value));
        l.setFont(new Font("SansSerif", Font.BOLD, 12)); v.setFont(new Font("SansSerif", Font.BOLD, 30)); v.setForeground(GREEN);
        p.add(l); p.add(Box.createVerticalStrut(10)); p.add(v); return p;
    }

    private void showWithMenu(JPanel content) {
        JPanel shell = new JPanel(new BorderLayout());
        JPanel menu = new JPanel(); menu.setBackground(current.admin?new Color(23,75,53):GREEN); menu.setPreferredSize(new Dimension(205, 0));
        menu.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 12)); menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("CampusClean"); brand.setForeground(Color.WHITE); brand.setFont(new Font("SansSerif", Font.BOLD, 21)); menu.add(brand);
        menu.add(Box.createVerticalStrut(12)); JLabel role=new JLabel(current.admin?"ADMIN PORTAL":"STUDENT PORTAL");role.setForeground(Color.WHITE);menu.add(role);menu.add(Box.createVerticalStrut(15));
        if(current.admin){nav(menu,"Admin Dashboard",this::admin);nav(menu,"Report Management",this::reports);nav(menu,"Student Accounts",this::students);nav(menu,"Leaderboard",this::leaderboard);nav(menu,"Awards & Certificates",this::awards);}else{nav(menu,"Student Dashboard",this::dashboard);nav(menu,"My Reports",this::reports);nav(menu,"Campaigns",this::campaigns);nav(menu,"Leaderboard",this::leaderboard);nav(menu,"My Awards",this::awards);nav(menu,"Clean Campus Tips",this::tips);}
        menu.add(Box.createVerticalGlue());
        JLabel who = new JLabel(current.fullName); who.setForeground(Color.WHITE); menu.add(who);
        nav(menu, "Log Out", () -> { data.activities.push(current.username + " logged out"); save(); current = null; welcome(); });
        shell.add(menu, BorderLayout.WEST); shell.add(content, BorderLayout.CENTER); show(shell);
    }

    private void nav(JPanel menu, String label, Runnable action) {
        JButton b = new JButton(label); b.setHorizontalAlignment(SwingConstants.LEFT); b.setForeground(Color.WHITE);
        b.setBackground(GREEN); b.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8)); b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.addActionListener(e -> action.run()); menu.add(b);
    }

    private JButton button(String text) {
        JButton b = new JButton(text); b.setBackground(GREEN); b.setForeground(Color.WHITE); b.setFocusPainted(false); return b;
    }

    private void show(JPanel panel) { frame.setContentPane(panel); frame.revalidate(); frame.repaint(); }
    private void message(String text) { JOptionPane.showMessageDialog(frame, text, "CampusClean", JOptionPane.INFORMATION_MESSAGE); }

    // Custom resizable array for users.
    static class UserList implements Serializable {
        private static final long serialVersionUID = 1L;
        private User[] items = new User[2]; private int count;
        // Hashtable gives fast username lookup during login and registration.
        private Hashtable<String, User> byUsername = new Hashtable<>();

        void add(User u) {
            if (count == items.length) items = Arrays.copyOf(items, items.length * 2);
            items[count++] = u;
            byUsername.put(u.username.toLowerCase(Locale.ROOT), u);
        }
        int size() { return count; }
        User find(String name) {
            if (name == null) return null;
            return byUsername.get(name.toLowerCase(Locale.ROOT));
        }
        void rebuildHashtable() {
            byUsername = new Hashtable<>();
            for (int i = 0; i < count; i++) {
                if (items[i] != null) byUsername.put(items[i].username.toLowerCase(Locale.ROOT), items[i]);
            }
        }
        User[] toArray() { return Arrays.copyOf(items, count); }
    }

    static class User implements Serializable {
        private static final long serialVersionUID = 1L;
        String fullName, username, password; boolean admin, demo; String award; int points; String[] joined = new String[0];
        User(String n, String u, String p, boolean a) { fullName=n; username=u; password=p; admin=a; }
        boolean hasJoined(String name) { for (String s : joined) if (s.equals(name)) return true; return false; }
        void join(String name) { if (!hasJoined(name)) { joined = Arrays.copyOf(joined, joined.length + 1); joined[joined.length - 1] = name; } }
    }

    static class Report implements Serializable {
        private static final long serialVersionUID = 1L;
        int id; String issue, location, details, reporter, status, date; byte[] before, after; String feedback=""; boolean maintenance, demo; int reward;
        Report(int id, String issue, String location, String details, String reporter) {
            this.id=id; this.issue=issue; this.location=location; this.details=details; this.reporter=reporter; status="Pending";
            date=LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
    }

    // FIFO linked queue for reports.
    static class ReportQueue implements Serializable {
        private static final long serialVersionUID = 1L;
        static class Node implements Serializable { private static final long serialVersionUID=1L; Report value; Node next; Node(Report r){value=r;} }
        private Node front, rear; private int count;
        void enqueue(Report r) { Node n=new Node(r); if (rear==null) front=rear=n; else {rear.next=n; rear=n;} count++; }
        int size(){return count;}
        Report get(int index){ if(index<0||index>=count) throw new IndexOutOfBoundsException(); Node n=front; for(int i=0;i<index;i++) n=n.next; return n.value; }
        Report byId(int id) {
            for (Node n = front; n != null; n = n.next)
                if (n.value.id == id) return n.value;
            return null;
        }
        Report[] toArray() {
            Report[] result = new Report[count]; int i = 0;
            for (Node n = front; n != null; n = n.next) result[i++] = n.value;
            return result;
        }
        // Advanced technique: binary-heap priority queue for admin triage.
        // Pending first, then In Progress; oldest report ID first within each status.
        Report nextUnresolved() {
            PriorityQueue<Report> heap = new PriorityQueue<>(Comparator
                    .comparingInt((Report r) -> r.status.equals(REVIEW) ? 0 : r.status.equals("Pending") ? 1 : 2)
                    .thenComparingInt(r -> r.id));
            for (Node n = front; n != null; n = n.next)
                if (!n.value.demo && (n.value.status.equals(REVIEW)||n.value.status.equals("Pending")||n.value.status.equals("In Progress"))) heap.offer(n.value);
            return heap.peek();
        }
    }

    // Stack for recent activity; newest activity appears first.
    static class ActivityStack implements Serializable {
        private static final long serialVersionUID = 1L;
        private String[] items = new String[5]; private int top=-1;
        void push(String s){if(top+1==items.length) items=Arrays.copyOf(items,items.length*2); items[++top]=LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))+" - "+s;}
        String describe(int limit){if(top<0)return "No recent activity yet."; StringBuilder b=new StringBuilder(); for(int i=top,n=0;i>=0&&n<limit;i--,n++)b.append(items[i]).append('\n'); return b.toString();}
    }

    static class Data implements Serializable {
        private static final long serialVersionUID = 1L;
        UserList users=new UserList(); ReportQueue reports=new ReportQueue(); ActivityStack activities=new ActivityStack(); int nextId=1001;
    }
}



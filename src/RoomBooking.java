
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.StringTokenizer;
import java.util.UUID;
import java.util.regex.Pattern;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Callback;
import javafx.util.Duration;
import javafx.util.StringConverter;

/**
 * The Class InReader.
 */
class InReader {
	static BufferedReader reader;
	static StringTokenizer tokenizer;

	/** call this method to initialize reader for InputStream */
	static void init(InputStream input) {
		reader = new BufferedReader(
				new InputStreamReader(input));
		tokenizer = new StringTokenizer("");
	}

	/** get next word */
	static String next() throws IOException {
		while (!tokenizer.hasMoreTokens()) {
			// TODO add check for eof if necessary
			tokenizer = new StringTokenizer(
					reader.readLine());
		}
		return tokenizer.nextToken();
	}

	static String nextLine() throws IOException {
		return reader.readLine();
	}

	static int nextInt() throws IOException {
		return Integer.parseInt(next());
	}

	static double nextDouble() throws IOException {
		return Double.parseDouble(next());
	}

	static float nextFloat() throws IOException {
		return Float.parseFloat(next());
	}
}

/**
 * The Class RoomBooking.
 */
public class RoomBooking extends Application implements Serializable {
	private static final long serialVersionUID = -1989866528719736882L;
	/** The room. */
	private Room room;

	/** The rooms. */
	private List<Room> rooms, room_req;

	/** The admin list. */
	private List<Admin> admin_list;

	/** The faculty list. */
	private List<Faculty> faculty_list;

	/** The student list. */
	private List<Student> student_list;

	/** The course data. */
	private CourseDatabase course_data;

	/**
	 * Instantiates a new room booking.
	 *
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public RoomBooking() throws IOException, ClassNotFoundException {
		rooms = new ArrayList<Room>();
		room_req = new ArrayList<Room>();
		List<Room> courseSlots = retrieve_roominfo();
		File f1 = new File("./src/AdminList");
		File f2 = new File("./src/FacultyList");
		File f3 = new File("./src/StudentList");
		File f4 = new File("./src/RoomBookedList");
		File f5 = new File("./src/RoomRequestList");
		if (!f1.exists()) {
			admin_list = new ArrayList<Admin>();
			serialize_Adminlist(admin_list);
		} else {
			admin_list = deserialize_adminlist();
		}
		if (!f2.exists()) {
			faculty_list = new ArrayList<Faculty>();
			serialize_Facultylist(faculty_list);
		} else {
			faculty_list = deserialize_facultylist();
		}
		if (!f3.exists()) {
			student_list = new ArrayList<Student>();
			serialize_Studentlist(student_list);
		} else {
			student_list = deserialize_studentlist();
		}
		if (!f4.exists()) {
			serialize_RoomBookedList(rooms);
		} else {
			rooms = deserialize_RoomBookedList();
		}
		if (!f5.exists()) {
			serialize_RoomReq(room_req);
		} else {
			room_req = deserialize_RoomReq();
		}
		course_data = new CourseDatabase();
		course_data.retrieve_course(courseSlots);
	}

	private static String parseCsvTimePart(String rawPart, boolean isEndPart, int startHour24) {
		String cleaned = rawPart.replace(":", "").trim().toUpperCase();
		boolean hasAm = cleaned.endsWith("AM");
		boolean hasPm = cleaned.endsWith("PM");
		if (hasAm || hasPm) {
			cleaned = cleaned.substring(0, cleaned.length() - 2).trim();
		}
		int val = Integer.parseInt(cleaned);
		int hour = val / 100;
		int min = val % 100;
		if (hasPm && hour < 12) {
			hour += 12;
		} else if (!hasAm && !hasPm) {
			if (hour < 8 || (isEndPart && hour < startHour24 && hour < 12)) {
				hour += 12;
			}
		}
		return String.format("%02d%02d", hour, min);
	}

	private static String parseCsvTimeRange(String rawRange) {
		String[] time = rawRange.trim().split("-");
		String startStr = parseCsvTimePart(time[0], false, 0);
		int startHour = Integer.parseInt(startStr) / 100;
		String endStr = parseCsvTimePart(time[1], true, startHour);
		return startStr + "-" + endStr;
	}

	private static int getRoomCapacity(String roomName) {
		String normalized = roomName == null ? "" : roomName.trim().toUpperCase();
		if (normalized.equals("SR 1"))
			return 120;
		if (normalized.startsWith("LH "))
			return 60;
		if (normalized.startsWith("LB "))
			return 30;
		return 60;
	}

	/**
	 * Retrieve roominfo.
	 *
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	private List<Room> retrieve_roominfo() throws IOException {
		List<Room> courseSlots = new ArrayList<Room>();
		try (BufferedReader infile = new BufferedReader(new FileReader("./src/AP_Project.csv"))) {
			infile.readLine();
			String nextline = infile.readLine();
			nextline = infile.readLine();
			while (nextline != null) {
				String[] fields = nextline.split(",");
				String course_name = fields[1].trim();
				int day_count = 0, i;
				for (i = 6; i < fields.length - 2; i++) {
					day_count += 1;
					String cell = fields[i].trim();
					if (!cell.equals("-") && !cell.equals("-\"")) {
						String[] entries = cell.split(";");
						for (int eIdx = 0; eIdx < entries.length; eIdx++) {
							String entry = entries[eIdx].trim();
							if (entry.isEmpty() || entry.equals("-"))
								continue;
							room = new Room();
							room.setcourse(course_name);
							room.setday(day_count);
							room.setaudience("CSE 5th Sem Sec-A");
							String[] time_venue = entry.split("\\$");
							room.settime(parseCsvTimeRange(time_venue[0]));
							String rawRoom = time_venue.length > 1 ? time_venue[1].replace('"', ' ').trim() : "";
							boolean unassigned = rawRoom.isEmpty() || rawRoom.equalsIgnoreCase("Unassigned")
									|| rawRoom.equals("-");
							room.setroom(unassigned ? "-" : rawRoom);
							room.setcapacity(unassigned ? 0 : getRoomCapacity(rawRoom));
							courseSlots.add(room);
							if (!unassigned) {
								rooms.add(room);
							}
						}
					}
				}
				for (; i < fields.length; i++) {
					if (!fields[i].trim().equals("-") && !fields[i].trim().equals("-\"")) {
						String[] Tut = fields[i].split(";");
						for (int j = 0; j < Tut.length; j++) {
							String[] day_time_venue = Tut[j].split("\\$");
							String[] Tut_rooms = day_time_venue[2].split("/");
							for (int k = 0; k < Tut_rooms.length; k++) {
								room = new Room();
								room.setcourse(course_name);
								room.setaudience("CSE 5th Sem Sec-A");
								room.setday(Integer.parseInt(day_time_venue[0].trim()));
								room.settime(parseCsvTimeRange(day_time_venue[1]));
								String rawRoom = Tut_rooms[k].replace('"', ' ').trim();
								boolean unassigned = rawRoom.isEmpty() || rawRoom.equalsIgnoreCase("Unassigned")
										|| rawRoom.equals("-");
								room.setroom(unassigned ? "-" : rawRoom);
								room.setcapacity(unassigned ? 0 : getRoomCapacity(rawRoom));
								courseSlots.add(room);
								if (!unassigned) {
									rooms.add(room);
								}
							}
						}
					}
				}
				nextline = infile.readLine();
			}
		}
		return courseSlots;
	}

	/**
	 * Serialize adminlist.
	 *
	 * @param admin_list the admin list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Adminlist(List<Admin> admin_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/AdminList"));
			outFile.writeObject(admin_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize facultylist.
	 *
	 * @param faculty_list the faculty list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Facultylist(List<Faculty> faculty_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/FacultyList"));
			outFile.writeObject(faculty_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize studentlist.
	 *
	 * @param student_list the student list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Studentlist(List<Student> student_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/StudentList"));
			outFile.writeObject(student_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize room booked list.
	 *
	 * @param room_list the room list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_RoomBookedList(List<Room> room_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/RoomBookedList"));
			outFile.writeObject(room_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Deserialize adminlist.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Admin> deserialize_adminlist() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/AdminList"));
			List<Admin> list = new ArrayList<Admin>();
			list = (List<Admin>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Deserialize facultylist.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Faculty> deserialize_facultylist() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/FacultyList"));
			List<Faculty> list = new ArrayList<Faculty>();
			list = (List<Faculty>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Deserialize studentlist.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Student> deserialize_studentlist() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/StudentList"));
			List<Student> list = new ArrayList<Student>();
			list = (List<Student>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Deserialize room booked list.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Room> deserialize_RoomBookedList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/RoomBookedList"));
			List<Room> list = new ArrayList<Room>();
			list = (List<Room>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Serialize room req.
	 *
	 * @param room_list the room list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_RoomReq(List<Room> room_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/RoomRequestList"));
			outFile.writeObject(room_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Deserialize room req.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Room> deserialize_RoomReq() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		File f = new File("./src/RoomRequestList");
		try {
			if (!f.exists()) {
				return new ArrayList<Room>();
			}
			inFile = new ObjectInputStream(new FileInputStream("./src/RoomRequestList"));
			List<Room> list = new ArrayList<Room>();
			list = (List<Room>) inFile.readObject();
			return list;
		} finally {
			if (inFile != null)
				inFile.close();
		}
	}

	/**
	 * The main method.
	 *
	 * @param args the arguments
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static void main(final String[] args) throws IOException, ClassNotFoundException {
		int webPort = 8080;
		for (int i = 0; i < args.length; i++) {
			if ("--port".equals(args[i]) && i + 1 < args.length) {
				try {
					webPort = Integer.parseInt(args[i + 1]);
				} catch (NumberFormatException ignored) {
				}
			}
			if ("--web-only".equals(args[i])) {
				try {
					WebPortal.startServer(webPort);
					System.out.println("Classroom Booking Web Portal listening on http://localhost:" + webPort);
					Thread.currentThread().join();
				} catch (Exception e) {
					e.printStackTrace();
				}
				return;
			}
		}
		WebPortal.startAsync(webPort);
		launch(args);
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see javafx.application.Application#start(javafx.stage.Stage)
	 */
	@Override
	public void start(final Stage primaryStage) throws Exception {
		new mainPage().MainPage(primaryStage);
	}
}

/**
 * The Class User.
 */
class User extends mainPage implements Serializable {
	private static final long serialVersionUID = 614652043311555495L;

	/** The room name. */
	private transient String room_name = "", Sdate = "", time_slot = "";

	/** The booked. */
	private volatile transient boolean booked = false;

	/** The week day. */
	private transient int week_day = 0;

	/** The list. */
	private volatile List<Room> list;

	/** The room req. */
	public volatile List<Room> room_req;

	/** The course 1. */
	public CourseDatabase course1 = new CourseDatabase();

	protected transient String currentOwnerEmail = "", currentOwnerRole = "";

	static String validateAdvanceBooking(LocalDate date, String roomName, String role) {
		LocalDate today = LocalDate.now();
		DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy");
		String r = roomName == null ? "" : roomName.trim();
		if ("SR 1".equalsIgnoreCase(r)) {
			LocalDate maxDate = today.plusMonths(1);
			if (date.isAfter(maxDate)) {
				return "Seminar Hall (SR 1) can only be booked up to 1 month in advance (max " + maxDate.format(fmt) + ").";
			}
			return null;
		}
		if ("Faculty".equalsIgnoreCase(role)) {
			LocalDate maxDate = today.plusDays(5);
			if (date.isAfter(maxDate)) {
				return "Faculty can only book rooms and labs up to 5 days in advance (max " + maxDate.format(fmt) + ").";
			}
		} else if ("Student".equalsIgnoreCase(role)) {
			LocalDate maxDate = today.plusDays(3);
			if (date.isAfter(maxDate)) {
				return "Students can only request rooms and labs up to 3 days in advance (max " + maxDate.format(fmt) + ").";
			}
		}
		return null;
	}

	private static void populateRooms(ComboBox<String> roomBox, String categoryFilter) {
		String previous = roomBox.getValue();
		roomBox.getItems().clear();
		boolean all = (categoryFilter == null || categoryFilter.equals("All Rooms"));
		if (all || categoryFilter.equals("Seminar Room (SR 1)")) {
			roomBox.getItems().add("SR 1");
		}
		if (all || categoryFilter.equals("Building 1 Smart Classrooms")) {
			roomBox.getItems().addAll("LH 111", "LH 112", "LH 113", "LH 121", "LH 122", "LH 123", "LH 131", "LH 132",
					"LH 133");
		}
		if (all || categoryFilter.equals("Building 2 Classrooms")) {
			roomBox.getItems().addAll("LH 231", "LH 232", "LH 233", "LH 234", "LH 235", "LH 236");
		}
		if (all || categoryFilter.equals("Labs (LB 1 - LB 14)")) {
			for (int i = 1; i <= 14; i++) {
				roomBox.getItems().add("LB " + i);
			}
		}
		if (previous != null && roomBox.getItems().contains(previous)) {
			roomBox.setValue(previous);
		} else {
			roomBox.getSelectionModel().clearSelection();
		}
	}

	static int parseTime24ToMinutes(String text) {
		if (text == null || !text.trim().matches("\\d{1,2}:\\d{2}")) {
			return -1;
		}
		String[] parts = text.trim().split(":");
		int hh = Integer.parseInt(parts[0]);
		int mm = Integer.parseInt(parts[1]);
		if (hh < 0 || hh > 23 || mm < 0 || mm > 59) {
			return -1;
		}
		return hh * 60 + mm;
	}

	static int parseTime12ToMinutes(String text, String meridiem) {
		if (text == null) {
			return -1;
		}
		String t = text.trim().toUpperCase();
		String m = meridiem == null ? "" : meridiem.trim().toUpperCase();
		if (t.endsWith("AM") || t.endsWith("PM")) {
			m = t.endsWith("AM") ? "AM" : "PM";
			t = t.substring(0, t.length() - 2).trim();
		}
		if (m.isEmpty()) {
			return parseTime24ToMinutes(t);
		}
		if (!t.matches("\\d{1,2}:\\d{2}")) {
			return -1;
		}
		String[] parts = t.split(":");
		int hh = Integer.parseInt(parts[0]);
		int mm = Integer.parseInt(parts[1]);
		if (hh < 1 || hh > 12 || mm < 0 || mm > 59) {
			return -1;
		}
		if ("AM".equals(m)) {
			if (hh == 12)
				hh = 0;
		} else if ("PM".equals(m)) {
			if (hh < 12)
				hh += 12;
		} else {
			return -1;
		}
		return hh * 60 + mm;
	}

	static String formatTime12(int totalMinutes) {
		int h24 = (totalMinutes / 60) % 24;
		int mm = totalMinutes % 60;
		String ap = h24 >= 12 ? "PM" : "AM";
		int h12 = h24 % 12;
		if (h12 == 0)
			h12 = 12;
		return String.format("%02d:%02d %s", h12, mm, ap);
	}

	private static int parseHHMMToMinutes(String hhmm) {
		if (hhmm == null || !hhmm.trim().matches("\\d{3,4}")) {
			return -1;
		}
		int val = Integer.parseInt(hhmm.trim());
		int hh = val / 100;
		int mm = val % 100;
		if (hh < 0 || hh > 24 || mm < 0 || mm > 59) {
			return -1;
		}
		return hh * 60 + mm;
	}

	static String formatTime24(int totalMinutes) {
		return String.format("%02d%02d", totalMinutes / 60, totalMinutes % 60);
	}

	private static void attachTimeInputFilter(final TextField field) {
		field.textProperty().addListener(new ChangeListener<String>() {
			@Override
			public void changed(ObservableValue<? extends String> obs, String oldVal, String newVal) {
				if (newVal == null) {
					return;
				}
				String cleaned = newVal.replaceAll("[^0-9:]", "");
				int colonIdx = cleaned.indexOf(':');
				if (colonIdx != -1) {
					String hrs = cleaned.substring(0, Math.min(2, colonIdx));
					String mins = cleaned.substring(colonIdx + 1).replace(":", "");
					if (mins.length() > 2) {
						mins = mins.substring(0, 2);
					}
					cleaned = hrs + ":" + mins;
				} else if (cleaned.length() > 2) {
					cleaned = cleaned.substring(0, 2);
				}
				if (!newVal.equals(cleaned)) {
					field.setText(cleaned);
				}
			}
		});
	}

	static int toWeekDay(LocalDate date) {
		return date.getDayOfWeek().getValue();
	}

	private static void showMenuMessage(ContextMenu menu, javafx.scene.Node anchor, Side side, String text,
			String color) {
		menu.getItems().clear();
		MenuItem item = new MenuItem(text);
		item.setStyle("-fx-text-fill: " + color + ";");
		menu.getItems().add(item);
		menu.show(anchor, side, 0, 0);
	}

	static boolean isSlotConflict(List<Room> bookedRooms, String roomName, int weekDay, String sDate, int startMins,
			int endMins) {
		if (bookedRooms == null) {
			return false;
		}
		for (Room r : bookedRooms) {
			if (r.getRoom() == null || !r.getRoom().equals(roomName)) {
				continue;
			}
			if (r.getDay() != weekDay) {
				continue;
			}
			if (r.getdate() != null && !r.getdate().equals(sDate)) {
				continue;
			}
			if (r.gettime() == null) {
				continue;
			}
			String[] parts = r.gettime().split("-");
			if (parts.length != 2) {
				continue;
			}
			int existingStart = parseHHMMToMinutes(parts[0]);
			int existingEnd = parseHHMMToMinutes(parts[1]);
			if (existingStart < 0 || existingEnd < 0) {
				continue;
			}
			if (startMins < existingEnd && endMins > existingStart) {
				return true;
			}
		}
		return false;
	}

	protected static class DashboardShell {
		final BorderPane root;
		final StackPane contentPane;
		final ScrollPane contentScroll;
		final Label headerTitle;
		final Label headerSubtitle;
		final List<Button> allButtons;
		final List<Button> compactButtons;
		final Button backBtn;
		private Button currentBtn;
		private Button homeBtn;
		private boolean navigatingBack = false;
		private final java.util.Deque<Button> backStack = new java.util.ArrayDeque<Button>();
		private final java.util.Map<Button, Button> navToCompact = new java.util.HashMap<Button, Button>();

		DashboardShell(BorderPane root, StackPane contentPane, ScrollPane contentScroll, Label headerTitle,
				Label headerSubtitle, List<Button> allButtons, List<Button> compactButtons, Button backBtn) {
			this.root = root;
			this.contentPane = contentPane;
			this.contentScroll = contentScroll;
			this.headerTitle = headerTitle;
			this.headerSubtitle = headerSubtitle;
			this.allButtons = allButtons;
			this.compactButtons = compactButtons;
			this.backBtn = backBtn;
			for (int i = 0; i < allButtons.size() && i < compactButtons.size(); i++) {
				navToCompact.put(allButtons.get(i), compactButtons.get(i));
			}
			if (!allButtons.isEmpty()) {
				this.homeBtn = allButtons.get(0);
			}
		}

		void goBack() {
			Button target = !backStack.isEmpty() ? backStack.pop() : homeBtn;
			if (target != null && target != currentBtn) {
				navigatingBack = true;
				try {
					target.fire();
				} finally {
					navigatingBack = false;
				}
			}
		}

		void setActive(Button activeBtn, String title, String subtitle) {
			if (currentBtn == null) {
				homeBtn = activeBtn;
			} else if (activeBtn != currentBtn && !navigatingBack) {
				backStack.push(currentBtn);
			}
			currentBtn = activeBtn;
			boolean showBack = !backStack.isEmpty() || (homeBtn != null && currentBtn != homeBtn);
			if (backBtn != null) {
				backBtn.setVisible(showBack);
				backBtn.setManaged(showBack);
			}

			Button activeCompact = navToCompact.get(activeBtn);
			for (Button b : allButtons) {
				b.getStyleClass().removeAll("sidebar-btn", "sidebar-btn-active");
				b.getStyleClass().add(b == activeBtn ? "sidebar-btn-active" : "sidebar-btn");
			}
			for (Button cb : compactButtons) {
				cb.getStyleClass().removeAll("compact-tab-btn", "compact-tab-btn-active");
				cb.getStyleClass().add(cb == activeCompact ? "compact-tab-btn-active" : "compact-tab-btn");
			}
			headerTitle.setText(title);
			headerSubtitle.setText(subtitle);
			contentScroll.setVvalue(0);
		}

		void setContent(Node node) {
			contentPane.getChildren().setAll(node);
			animateEntrance(node);
		}
	}

	protected static String getInitials(String name) {
		if (name == null || name.trim().isEmpty())
			return "U";
		String[] parts = name.trim().split("\\s+");
		if (parts.length == 1)
			return parts[0].substring(0, 1).toUpperCase();
		return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
	}

	protected static Button createSidebarButton(String text, String iconPath) {
		Button btn = new Button(text);
		btn.getStyleClass().add("sidebar-btn");
		btn.setMaxWidth(Double.MAX_VALUE);
		btn.setMinHeight(40);
		if (iconPath != null) {
			File f = new File(iconPath);
			if (f.exists()) {
				try {
					ImageView iv = new ImageView(new Image(new FileInputStream(f)));
					iv.setFitWidth(18);
					iv.setFitHeight(18);
					iv.setPreserveRatio(true);
					StackPane iconWrap = new StackPane(iv);
					iconWrap.setMinSize(22, 18);
					iconWrap.setPrefSize(22, 18);
					iconWrap.setAlignment(Pos.CENTER);
					btn.setGraphic(iconWrap);
				} catch (FileNotFoundException ignored) {
				}
			}
		}
		addButtonPressScale(btn);
		return btn;
	}

	protected DashboardShell createDashboardShell(Profile profile, String roleLabel, Button[] navButtons, Button logoutBtn)
	{
		final VBox sidebar=new VBox(6);
		sidebar.setPrefWidth(240);
		sidebar.setMinWidth(240);
		sidebar.setPadding(new Insets(22, 14, 18, 14));
		sidebar.getStyleClass().add("apple-sidebar");

		HBox userCard=new HBox(12);
		userCard.setAlignment(Pos.CENTER_LEFT);
		userCard.setPadding(new Insets(8, 8, 18, 8));

		Label avatar=new Label(getInitials(profile.getname()));
		avatar.getStyleClass().add("apple-avatar");
		avatar.setMinSize(42, 42);
		avatar.setPrefSize(42, 42);
		avatar.setAlignment(Pos.CENTER);

		VBox userMeta=new VBox(3);
		Label userNameLbl=new Label(profile.getname());
		userNameLbl.getStyleClass().add("apple-sidebar-username");
		userNameLbl.setWrapText(true);
		Label rolePill=new Label(roleLabel);
		rolePill.getStyleClass().add("apple-role-pill");
		userMeta.getChildren().addAll(userNameLbl, rolePill);
		userCard.getChildren().addAll(avatar, userMeta);

		Region divider=new Region();
		divider.setPrefHeight(1);
		divider.getStyleClass().add("apple-divider");
		VBox.setMargin(divider, new Insets(0, 4, 10, 4));

		sidebar.getChildren().addAll(userCard, divider);
		List<Button> allBtns=new ArrayList<Button>();
		List<Button> compactBtns=new ArrayList<Button>();
		final HBox compactTabBar=new HBox(8);
		compactTabBar.setAlignment(Pos.CENTER_LEFT);
		compactTabBar.setPadding(new Insets(10, 14, 10, 14));

		for (final Button b : navButtons)
		{
			sidebar.getChildren().add(b);
			allBtns.add(b);
			Button cb=new Button(b.getText());
			cb.getStyleClass().add("compact-tab-btn");
			cb.setMinWidth(Region.USE_PREF_SIZE);
			cb.setOnAction(new EventHandler<ActionEvent>()
			{
				@Override
				public void handle(ActionEvent ev)
				{
					b.fire();
				}
			});
			addButtonPressScale(cb);
			compactBtns.add(cb);
			compactTabBar.getChildren().add(cb);
		}
		Region spacer=new Region();
		VBox.setVgrow(spacer, Priority.ALWAYS);
		sidebar.getChildren().addAll(spacer, logoutBtn);
		allBtns.add(logoutBtn);

		Button compactLogout=new Button(logoutBtn.getText());
		compactLogout.getStyleClass().add("compact-tab-btn");
		compactLogout.setMinWidth(Region.USE_PREF_SIZE);
		compactLogout.setOnAction(new EventHandler<ActionEvent>()
		{

	@Override
			public void handle(ActionEvent ev)
			{
				logoutBtn.fire();
			}
		});
		addButtonPressScale(compactLogout);
		compactBtns.add(compactLogout);
		compactTabBar.getChildren().add(compactLogout);

		final ScrollPane compactTabScroll=new ScrollPane(compactTabBar);
		compactTabScroll.setFitToHeight(true);
		compactTabScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
		compactTabScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
		compactTabScroll.getStyleClass().add("compact-tab-scroll");
		compactTabScroll.setVisible(false);
		compactTabScroll.managedProperty().bind(compactTabScroll.visibleProperty());

		final HBox topBar=new HBox(12);
		topBar.setAlignment(Pos.CENTER_LEFT);
		topBar.setPadding(new Insets(16, 28, 16, 28));
		topBar.getStyleClass().add("apple-topbar");

		final Button dashBackBtn = new Button("\u2190 Back");
		dashBackBtn.getStyleClass().add("apple-back-btn");
		dashBackBtn.setMinWidth(Region.USE_PREF_SIZE);
		dashBackBtn.setVisible(false);
		dashBackBtn.setManaged(false);
		dashBackBtn.setTooltip(new javafx.scene.control.Tooltip("Go back"));
		addButtonPressScale(dashBackBtn);

		Label headerTitle=new Label("My Profile");
		headerTitle.getStyleClass().add("apple-title-lg");
		headerTitle.setWrapText(true);
		Label headerSub=new Label("Welcome back, "+profile.getname());
		headerSub.getStyleClass().add("apple-subtitle");
		headerSub.setWrapText(true);
		VBox titleBox=new VBox(2, headerTitle, headerSub);
		HBox.setHgrow(titleBox, Priority.ALWAYS);

		final Button liveClockBtn = new Button();
		liveClockBtn.getStyleClass().add("apple-clock-btn");
		liveClockBtn.setMinWidth(Region.USE_PREF_SIZE);
		final DateTimeFormatter fullClockFmt = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy · hh:mm:ss a");
		final DateTimeFormatter compactClockFmt = DateTimeFormatter.ofPattern("dd MMM · HH:mm:ss");
		final boolean[] compactClockMode = new boolean[] { false };
		final Runnable refreshClockText = new Runnable() {
			@Override
			public void run() {
				LocalDateTime now = LocalDateTime.now();
				liveClockBtn.setText(now.format(compactClockMode[0] ? compactClockFmt : fullClockFmt));
			}
		};
		refreshClockText.run();
		final Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				refreshClockText.run();
			}
		}));
		clockTimeline.setCycleCount(Animation.INDEFINITE);
		clockTimeline.play();

		final Popup calPopup = new Popup();
		calPopup.setAutoHide(true);
		final YearMonth[] shownYm = new YearMonth[] { YearMonth.now() };
		final VBox calBox = new VBox(12);
		calBox.setPadding(new Insets(16));
		calBox.getStyleClass().add("apple-calendar-popup");
		calBox.setPrefWidth(296);

		final Label monthLbl = new Label();
		monthLbl.getStyleClass().add("apple-title-md");
		final GridPane calGrid = new GridPane();
		calGrid.setHgap(6);
		calGrid.setVgap(6);
		calGrid.setAlignment(Pos.CENTER);

		final Runnable renderCalendarGrid = new Runnable() {
			@Override
			public void run() {
				calGrid.getChildren().clear();
				monthLbl.setText(shownYm[0].format(DateTimeFormatter.ofPattern("MMMM yyyy")));
				String[] days = new String[] { "Su", "Mo", "Tu", "We", "Th", "Fr", "Sa" };
				for (int d = 0; d < 7; d++) {
					Label dl = new Label(days[d]);
					dl.getStyleClass().add("apple-cal-dow");
					dl.setMinSize(34, 24);
					dl.setAlignment(Pos.CENTER);
					calGrid.add(dl, d, 0);
				}
				LocalDate first = shownYm[0].atDay(1);
				int offset = first.getDayOfWeek().getValue() % 7;
				int len = shownYm[0].lengthOfMonth();
				LocalDate today = LocalDate.now();
				int col = offset;
				int row = 1;
				for (int day = 1; day <= len; day++) {
					LocalDate cur = shownYm[0].atDay(day);
					Label cell = new Label(String.valueOf(day));
					cell.setMinSize(34, 34);
					cell.setPrefSize(34, 34);
					cell.setAlignment(Pos.CENTER);
					if (cur.equals(today)) {
						cell.getStyleClass().add("apple-cal-today");
					} else {
						cell.getStyleClass().add("apple-cal-day");
					}
					calGrid.add(cell, col, row);
					col++;
					if (col == 7) {
						col = 0;
						row++;
					}
				}
			}
		};

		Button prevMo = new Button("\u2039");
		prevMo.getStyleClass().add("apple-ghost-btn");
		Button todayMo = new Button("Today");
		todayMo.getStyleClass().add("apple-ghost-btn");
		Button nextMo = new Button("\u203A");
		nextMo.getStyleClass().add("apple-ghost-btn");

		prevMo.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				shownYm[0] = shownYm[0].minusMonths(1);
				renderCalendarGrid.run();
			}
		});
		todayMo.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				shownYm[0] = YearMonth.now();
				renderCalendarGrid.run();
			}
		});
		nextMo.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				shownYm[0] = shownYm[0].plusMonths(1);
				renderCalendarGrid.run();
			}
		});

		Region calSp = new Region();
		HBox.setHgrow(calSp, Priority.ALWAYS);
		HBox calHeader = new HBox(4, monthLbl, calSp, prevMo, todayMo, nextMo);
		calHeader.setAlignment(Pos.CENTER_LEFT);
		Label calFoot = new Label("Today: " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
		calFoot.getStyleClass().add("apple-cal-foot");
		calBox.getChildren().addAll(calHeader, calGrid, calFoot);
		calPopup.getContent().add(calBox);

		liveClockBtn.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				if (calPopup.isShowing()) {
					calPopup.hide();
				} else if (liveClockBtn.getScene() != null && liveClockBtn.getScene().getWindow() != null) {
					mainPage.syncThemeClass(calBox);
					shownYm[0] = YearMonth.now();
					renderCalendarGrid.run();
					javafx.geometry.Bounds b = liveClockBtn.localToScreen(liveClockBtn.getBoundsInLocal());
					if (b != null) {
						calPopup.show(liveClockBtn, Math.max(12, b.getMaxX() - 296), b.getMaxY() + 6);
					}
				}
			}
		});
		addButtonPressScale(liveClockBtn);

		final Button themeToggleBtn = new Button();
		themeToggleBtn.getStyleClass().add("apple-theme-toggle");
		themeToggleBtn.setMinSize(36, 36);
		themeToggleBtn.setPrefSize(36, 36);
		themeToggleBtn.setMaxSize(36, 36);
		addButtonPressScale(themeToggleBtn);

		final Runnable refreshThemeToggle = new Runnable() {
			@Override
			public void run() {
				boolean dark = mainPage.isDarkThemeEnabled();
				themeToggleBtn.setText(dark ? "\u263E" : "\u2600");
				themeToggleBtn.getStyleClass().removeAll("apple-theme-toggle-light", "apple-theme-toggle-dark");
				themeToggleBtn.getStyleClass().add(dark ? "apple-theme-toggle-dark" : "apple-theme-toggle-light");
				themeToggleBtn.setTooltip(new javafx.scene.control.Tooltip(dark ? "Switch to Light theme" : "Switch to Dark theme"));
				mainPage.syncThemeClass(calBox);
			}
		};
		refreshThemeToggle.run();

		HBox topRightControls = new HBox(10, liveClockBtn, themeToggleBtn);
		topRightControls.setAlignment(Pos.CENTER_RIGHT);
		topBar.getChildren().addAll(dashBackBtn, titleBox, topRightControls);

		final VBox topHeaderStack=new VBox(topBar, compactTabScroll);

		final StackPane contentPane=new StackPane();
		contentPane.setPadding(new Insets(24));
		contentPane.getStyleClass().add("apple-canvas");

		final ScrollPane contentScroll=new ScrollPane(contentPane);
		contentScroll.setFitToWidth(true);
		contentScroll.setFitToHeight(true);
		contentScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
		contentScroll.getStyleClass().add("apple-scroll");

		final BorderPane mainArea=new BorderPane();
		mainArea.setTop(topHeaderStack);
		mainArea.setCenter(contentScroll);

		final BorderPane root=new BorderPane();
		root.setLeft(sidebar);
		root.setCenter(mainArea);
		mainPage.syncThemeClass(root);

		themeToggleBtn.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				mainPage.setDarkThemeEnabled(!mainPage.isDarkThemeEnabled());
				mainPage.syncThemeClass(root);
				if (root.getScene() != null && root.getScene().getRoot() != null) {
					mainPage.syncThemeClass(root.getScene().getRoot());
				}
				refreshThemeToggle.run();
			}
		});

		root.widthProperty().addListener(new ChangeListener<Number>()
		{
			@Override
			public void changed(ObservableValue<? extends Number> obs, Number oldW, Number newW)
			{
				double w=newW.doubleValue();
				boolean compact=w<780;
				if (compact && root.getLeft()!=null)
				{
					root.setLeft(null);
				}
				else if (!compact && root.getLeft()==null)
				{
					root.setLeft(sidebar);
				}
				compactTabScroll.setVisible(compact);
				compactClockMode[0] = w < 560;
				refreshClockText.run();
				topBar.setPadding(compact ? new Insets(12, 16, 12, 16) : new Insets(16, 28, 16, 28));
				contentPane.setPadding(compact ? new Insets(14) : new Insets(24));
			}
		});

		final DashboardShell shell = new DashboardShell(root, contentPane, contentScroll, headerTitle, headerSub, allBtns, compactBtns, dashBackBtn);
		dashBackBtn.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent ev) {
				shell.goBack();
			}
		});
		return shell;
	}

	protected VBox createProfileCard(final Profile profile, boolean includeStudentFields) {
		final VBox card = new VBox(20);
		card.setMaxWidth(Double.MAX_VALUE);
		card.setMaxHeight(Region.USE_PREF_SIZE);
		card.setPadding(new Insets(4, 0, 20, 0));
		card.getStyleClass().add("apple-page-section");

		FlowPane topRow = new FlowPane(14, 10);
		topRow.setAlignment(Pos.CENTER_LEFT);
		Label avatar = new Label(getInitials(profile.getname()));
		avatar.getStyleClass().add("apple-avatar");
		avatar.setStyle("-fx-font-size: 20px;");
		avatar.setMinSize(54, 54);
		avatar.setPrefSize(54, 54);
		avatar.setAlignment(Pos.CENTER);

		VBox nameBlock = new VBox(4);
		Label nameLbl = new Label(profile.getname());
		nameLbl.getStyleClass().add("apple-title-lg");
		nameLbl.setWrapText(true);
		Label emailSub = new Label(profile.getemail());
		emailSub.getStyleClass().add("apple-subtitle");
		emailSub.setWrapText(true);
		nameBlock.getChildren().addAll(nameLbl, emailSub);

		String displayRole = "Admin".equalsIgnoreCase(profile.getusertype()) ? "HOD" : profile.getusertype();
		Label badge = new Label(displayRole);
		badge.getStyleClass().add("apple-role-pill");
		topRow.getChildren().addAll(avatar, nameBlock, badge);

		Region line = new Region();
		line.setPrefHeight(1);
		line.getStyleClass().add("apple-divider");

		GridPane details = new GridPane();
		details.setHgap(20);
		details.setVgap(14);
		final ColumnConstraints c1 = new ColumnConstraints();
		c1.setPercentWidth(36);
		final ColumnConstraints c2 = new ColumnConstraints();
		c2.setPercentWidth(64);
		details.getColumnConstraints().addAll(c1, c2);

		addProfileRow(details, 0, "Full Name", profile.getname());
		addProfileRow(details, 1, "Email ID", profile.getemail());
		addProfileRow(details, 2, "Account Type", displayRole);

		Label passKey = new Label("Password");
		passKey.getStyleClass().add("apple-kv-key");
		final Label passVal = new Label("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022");
		passVal.getStyleClass().add("apple-kv-val");
		final Button togglePass = new Button("Show");
		togglePass.getStyleClass().add("apple-ghost-btn");
		togglePass.setOnAction(new EventHandler<ActionEvent>() {
			private boolean shown = false;

			@Override
			public void handle(ActionEvent e) {
				shown = !shown;
				passVal.setText(shown ? profile.getpassword() : "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022");
				togglePass.setText(shown ? "Hide" : "Show");
			}
		});
		HBox passBox = new HBox(12, passVal, togglePass);
		passBox.setAlignment(Pos.CENTER_LEFT);
		details.add(passKey, 0, 3);
		details.add(passBox, 1, 3);

		if (includeStudentFields) {
			addProfileRow(details, 4, "Course / Program", profile.getprogram());
			addProfileRow(details, 5, "Branch", profile.getbranch());
			addProfileRow(details, 6, "Roll Number", profile.getrollno());
		} else if (profile.getidno() != null && !profile.getidno().trim().isEmpty()) {
			addProfileRow(details, 4, "ID No.", profile.getidno());
		}

		card.getChildren().addAll(topRow, line, details);
		return card;
	}

	protected VBox createProfileWithHistory(final Profile profile, boolean includeStudentFields) {
		VBox profileCard = createProfileCard(profile, includeStudentFields);
		Region divider = new Region();
		divider.setPrefHeight(1);
		divider.getStyleClass().add("apple-divider");
		VBox historyCard = createBookingsHistoryNode(profile, false, "Booking History (Past 1 Month)",
				"All accepted, pending, and cancelled bookings over the past 1 month");
		VBox wrapper = new VBox(20, profileCard, divider, historyCard);
		wrapper.setAlignment(Pos.TOP_LEFT);
		wrapper.setMaxWidth(Double.MAX_VALUE);
		return wrapper;
	}

	protected VBox createBookingsHistoryNode(final Profile profile, boolean todayOnly, String title, String subtitle) {
		List<BookingRecord> items = todayOnly ? getBookingsForUserToday(profile) : getBookingsHistoryPastMonth(profile);
		final TableView<HistoryRow> table = new TableView<HistoryRow>();
		table.setEditable(false);
		styleTable(table);
		table.setPrefHeight(todayOnly ? 380 : 250);
		table.setPlaceholder(new Label(todayOnly ? "No bookings or requests for today."
				: "No booking history in the past 1 month."));

		List<HistoryRow> rows = new ArrayList<HistoryRow>();
		for (BookingRecord rec : items) {
			String sched = (rec.slotDate != null && !rec.slotDate.isEmpty() ? rec.slotDate + " · " : "")
					+ safeStr(rec.timeSlot);
			rows.add(new HistoryRow(safeStr(rec.room), safeStr(rec.purpose), sched, safeStr(rec.status),
					safeStr(rec.bookedOnDate)));
		}

		TableColumn<HistoryRow, String> roomCol = new TableColumn<HistoryRow, String>("Room");
		roomCol.setMinWidth(85);
		roomCol.setMaxWidth(115);
		roomCol.setCellValueFactory(new PropertyValueFactory<HistoryRow, String>("room"));
		setWrappedColumn(roomCol);

		TableColumn<HistoryRow, String> purpCol = new TableColumn<HistoryRow, String>("Purpose");
		purpCol.setMinWidth(160);
		purpCol.setCellValueFactory(new PropertyValueFactory<HistoryRow, String>("purpose"));
		setWrappedColumn(purpCol);

		TableColumn<HistoryRow, String> schedCol = new TableColumn<HistoryRow, String>("Schedule");
		schedCol.setMinWidth(170);
		schedCol.setCellValueFactory(new PropertyValueFactory<HistoryRow, String>("schedule"));
		setWrappedColumn(schedCol);

		TableColumn<HistoryRow, String> statusCol = new TableColumn<HistoryRow, String>("Status");
		statusCol.setMinWidth(100);
		statusCol.setMaxWidth(130);
		statusCol.setCellValueFactory(new PropertyValueFactory<HistoryRow, String>("status"));
		statusCol.setCellFactory(new Callback<TableColumn<HistoryRow, String>, TableCell<HistoryRow, String>>() {
			@Override
			public TableCell<HistoryRow, String> call(TableColumn<HistoryRow, String> param) {
				return new TableCell<HistoryRow, String>() {
					private final Label pill = new Label();
					@Override
					protected void updateItem(String item, boolean empty) {
						super.updateItem(item, empty);
						if (empty || item == null) {
							setGraphic(null);
						} else {
							pill.setText(item);
							pill.getStyleClass().removeAll("status-pill-success", "status-pill-error", "status-pill-info");
							if ("Accepted".equalsIgnoreCase(item)) {
								pill.getStyleClass().add("status-pill-success");
							} else if ("Cancelled".equalsIgnoreCase(item)) {
								pill.getStyleClass().add("status-pill-error");
							} else {
								pill.getStyleClass().add("status-pill-info");
							}
							pill.setPadding(new Insets(3, 10, 3, 10));
							setGraphic(pill);
						}
					}
				};
			}
		});

		table.getColumns().addAll(roomCol, purpCol, schedCol, statusCol);
		if (!todayOnly) {
			TableColumn<HistoryRow, String> dateCol = new TableColumn<HistoryRow, String>("Booked On");
			dateCol.setMinWidth(105);
			dateCol.setCellValueFactory(new PropertyValueFactory<HistoryRow, String>("bookedOn"));
			table.getColumns().add(dateCol);
		}
		table.setItems(FXCollections.observableArrayList(rows));
		return createTableCard(title, subtitle, table, null);
	}

	private static String safeStr(String s) {
		return s == null ? "" : s;
	}

	public static class HistoryRow {
		private final SimpleStringProperty room, purpose, schedule, status, bookedOn;

		HistoryRow(String room, String purpose, String schedule, String status, String bookedOn) {
			this.room = new SimpleStringProperty(room);
			this.purpose = new SimpleStringProperty(purpose);
			this.schedule = new SimpleStringProperty(schedule);
			this.status = new SimpleStringProperty(status);
			this.bookedOn = new SimpleStringProperty(bookedOn);
		}

		public String getRoom() { return room.get(); }
		public String getPurpose() { return purpose.get(); }
		public String getSchedule() { return schedule.get(); }
		public String getStatus() { return status.get(); }
		public String getBookedOn() { return bookedOn.get(); }
	}

	private static void addProfileRow(GridPane grid, int row, String key, String value) {
		Label k = new Label(key);
		k.getStyleClass().add("apple-kv-key");
		k.setWrapText(true);
		Label v = new Label(value != null ? value : "-");
		v.getStyleClass().add("apple-kv-val");
		v.setWrapText(true);
		grid.add(k, 0, row);
		grid.add(v, 1, row);
	}

	protected static String formatDayLabel(int day) {
		switch (day) {
			case 1:
				return "Mon";
			case 2:
				return "Tue";
			case 3:
				return "Wed";
			case 4:
				return "Thu";
			case 5:
				return "Fri";
			case 6:
				return "Sat";
			case 7:
				return "Sun";
			default:
				return "Day " + day;
		}
	}

	protected static <S> void styleTable(TableView<S> table) {
		table.getStyleClass().add("apple-table");
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
		table.setMinHeight(240);
		VBox.setVgrow(table, Priority.ALWAYS);
	}

	protected static <S> void setWrappedColumn(TableColumn<S, String> col) {
		col.setCellFactory(new Callback<TableColumn<S, String>, TableCell<S, String>>() {
			@Override
			public TableCell<S, String> call(TableColumn<S, String> param) {
				return new TableCell<S, String>() {
					private final Text text = new Text();
					{
						text.wrappingWidthProperty().bind(col.widthProperty().subtract(18));
						text.getStyleClass().add("apple-table-text");
					}

					@Override
					protected void updateItem(String item, boolean empty) {
						super.updateItem(item, empty);
						if (empty || item == null) {
							setGraphic(null);
						} else {
							text.setText(item);
							setGraphic(text);
						}
					}
				};
			}
		});
	}

	protected VBox createTableCard(String title, String subtitle, TableView<?> table, Node footerControls) {
		final VBox card = new VBox(16);
		card.setPadding(new Insets(4, 0, 12, 0));
		card.setMaxWidth(Double.MAX_VALUE);
		card.getStyleClass().add("apple-page-section");

		VBox head = new VBox(2);
		Label t = new Label(title);
		t.getStyleClass().add("apple-title-md");
		t.setWrapText(true);
		Label s = new Label(subtitle);
		s.getStyleClass().add("apple-subtitle");
		s.setWrapText(true);
		head.getChildren().addAll(t, s);

		card.getChildren().addAll(head, table);
		if (footerControls != null) {
			card.getChildren().add(footerControls);
		}
		return card;
	}

	protected static FlowPane createResponsiveFooter(Label statusBanner, Button primaryAction) {
		statusBanner.setWrapText(true);
		FlowPane footer = new FlowPane(12, 10);
		footer.setAlignment(Pos.CENTER_RIGHT);
		primaryAction.setMinWidth(Region.USE_PREF_SIZE);
		footer.getChildren().addAll(statusBanner, primaryAction);
		return footer;
	}

	private void renderRoomPanel(final Pane window, final String user, final boolean allowBooking) {
		try {
			list = deserialize_RoomBookedList();
			if (allowBooking) {
				room_req = deserialize_RoomReq();
			}
		} catch (ClassNotFoundException | IOException e) {
			e.printStackTrace();
			if (list == null)
				list = new ArrayList<Room>();
			if (room_req == null)
				room_req = new ArrayList<Room>();
		}

		final VBox card = new VBox(20);
		card.setMaxWidth(Double.MAX_VALUE);
		card.setMaxHeight(Region.USE_PREF_SIZE);
		card.setPadding(new Insets(4, 0, 18, 0));
		card.getStyleClass().add("apple-page-section");

		VBox headingBox = new VBox(4);
		String panelTitle = !allowBooking ? "Check Room Availability"
				: (user.contains("Student") && !user.equalsIgnoreCase("Student Request") ? "Request a Classroom"
						: "Book a Classroom");
		String panelSub = !allowBooking ? "Select a date, room, and time slot between 9:00 AM and 5:30 PM."
				: "Hours: 9:00 AM - 5:30 PM · Students: 3 days · Faculty: 5 days · Seminar Hall (SR 1): 1 month advance.";
		Label titleLbl = new Label(panelTitle);
		titleLbl.getStyleClass().add("apple-title-lg");
		titleLbl.setWrapText(true);
		Label subLbl = new Label(panelSub);
		subLbl.getStyleClass().add("apple-subtitle");
		subLbl.setWrapText(true);
		headingBox.getChildren().addAll(titleLbl, subLbl);

		final DatePicker datePicker = new DatePicker();
		datePicker.setMaxWidth(Double.MAX_VALUE);
		datePicker.setPrefHeight(42);
		datePicker.getStyleClass().add("apple-datepicker");
		final String pattern = "dd-MM-yyyy";
		datePicker.setPromptText("dd-mm-yyyy");
		final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(pattern);
		datePicker.setConverter(new StringConverter<LocalDate>() {
			@Override
			public String toString(LocalDate date) {
				return date != null ? dateFormatter.format(date) : "";
			}

			@Override
			public LocalDate fromString(String string) {
				if (string != null && !string.isEmpty())
					return LocalDate.parse(string, dateFormatter);
				else
					return null;
			}
		});

		final ComboBox<String> myComboBox = new ComboBox<String>();
		myComboBox.setEditable(false);
		myComboBox.setPromptText("All Rooms");
		myComboBox.getItems().addAll("All Rooms", "Seminar Room (SR 1)", "Building 1 Smart Classrooms",
				"Building 2 Classrooms", "Labs (LB 1 - LB 14)");
		myComboBox.setMaxWidth(Double.MAX_VALUE);
		myComboBox.setPrefHeight(42);
		myComboBox.getStyleClass().add("apple-combo");

		final ComboBox<String> myComboBox1 = new ComboBox<String>();
		myComboBox1.setEditable(false);
		myComboBox1.setPromptText("Select Room");
		populateRooms(myComboBox1, null);
		myComboBox.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				populateRooms(myComboBox1, myComboBox.getValue());
			}
		});
		myComboBox1.setMaxWidth(Double.MAX_VALUE);
		myComboBox1.setPrefHeight(42);
		myComboBox1.getStyleClass().add("apple-combo");

		final TextField uStart = new TextField();
		uStart.setPromptText("09:30");
		uStart.setPrefHeight(42);
		uStart.getStyleClass().add("apple-input");
		attachTimeInputFilter(uStart);
		HBox.setHgrow(uStart, Priority.ALWAYS);

		final ComboBox<String> startAmPm = new ComboBox<String>();
		startAmPm.getItems().addAll("AM", "PM");
		startAmPm.setValue("AM");
		startAmPm.setPrefHeight(42);
		startAmPm.setPrefWidth(84);
		startAmPm.setMinWidth(84);
		startAmPm.getStyleClass().add("apple-combo");
		HBox startInputRow = new HBox(8, uStart, startAmPm);

		final TextField uEnd = new TextField();
		uEnd.setPromptText("11:10");
		uEnd.setPrefHeight(42);
		uEnd.getStyleClass().add("apple-input");
		attachTimeInputFilter(uEnd);
		HBox.setHgrow(uEnd, Priority.ALWAYS);

		final ComboBox<String> endAmPm = new ComboBox<String>();
		endAmPm.getItems().addAll("AM", "PM");
		endAmPm.setValue("AM");
		endAmPm.setPrefHeight(42);
		endAmPm.setPrefWidth(84);
		endAmPm.setMinWidth(84);
		endAmPm.getStyleClass().add("apple-combo");
		HBox endInputRow = new HBox(8, uEnd, endAmPm);

		final TextField uPurpose = new TextField();
		uPurpose.setPromptText("e.g., Guest Lecture / Club Meeting");
		uPurpose.setPrefHeight(42);
		uPurpose.getStyleClass().add("apple-input");

		final TextField uAud = new TextField();
		uAud.setPromptText("e.g., CSE 5th Sem Sec-A");
		uAud.setPrefHeight(42);
		uAud.getStyleClass().add("apple-input");

		final VBox dateBox = labeledControl("Date", datePicker);
		final VBox capBox = labeledControl("Room / Building", myComboBox);
		final VBox roomBox = labeledControl("Room", myComboBox1);
		final VBox startBox = labeledControl("Start Time (12-hr)", startInputRow);
		final VBox endBox = labeledControl("End Time (12-hr)", endInputRow);
		final VBox audBox = labeledControl("Target Audience", uAud);
		final VBox purposeBox = labeledControl("Purpose / Event Title", uPurpose);

		final GridPane form = new GridPane();
		form.setHgap(16);
		form.setVgap(14);

		final Runnable relayoutForm = new Runnable() {
			private int lastCols = -1;

			@Override
			public void run() {
				double cw = card.getWidth() > 0 ? card.getWidth() : 700;
				int cols = cw < 440 ? 1 : (cw < 640 ? 2 : 3);
				if (cols == lastCols)
					return;
				lastCols = cols;
				form.getChildren().clear();
				form.getColumnConstraints().clear();
				for (int c = 0; c < cols; c++) {
					ColumnConstraints cc = new ColumnConstraints();
					cc.setPercentWidth(100.0 / cols);
					form.getColumnConstraints().add(cc);
				}
				if (cols == 3) {
					form.add(dateBox, 0, 0);
					form.add(capBox, 1, 0);
					form.add(roomBox, 2, 0);
					form.add(startBox, 0, 1);
					form.add(endBox, 1, 1);
					if (allowBooking) {
						form.add(audBox, 2, 1);
						form.add(purposeBox, 0, 2, 3, 1);
					}
				} else if (cols == 2) {
					form.add(dateBox, 0, 0);
					form.add(capBox, 1, 0);
					form.add(roomBox, 0, 1);
					form.add(startBox, 1, 1);
					form.add(endBox, 0, 2);
					if (allowBooking) {
						form.add(audBox, 1, 2);
						form.add(purposeBox, 0, 3, 2, 1);
					}
				} else {
					form.add(dateBox, 0, 0);
					form.add(capBox, 0, 1);
					form.add(roomBox, 0, 2);
					form.add(startBox, 0, 3);
					form.add(endBox, 0, 4);
					if (allowBooking) {
						form.add(audBox, 0, 5);
						form.add(purposeBox, 0, 6);
					}
				}
			}
		};
		relayoutForm.run();
		card.widthProperty().addListener(new ChangeListener<Number>() {
			@Override
			public void changed(ObservableValue<? extends Number> obs, Number oldW, Number newW) {
				relayoutForm.run();
			}
		});

		final Label statusBanner = new Label();
		statusBanner.setWrapText(true);
		statusBanner.setMaxWidth(Double.MAX_VALUE);
		statusBanner.setVisible(false);
		statusBanner.managedProperty().bind(statusBanner.visibleProperty());

		datePicker.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent arg0) {
				LocalDate date = datePicker.getValue();
				if (date != null && date.isBefore(LocalDate.now())) {
					setStatusBanner(statusBanner, "Please select today or a future date.", "error");
				} else {
					statusBanner.setVisible(false);
				}
			}
		});

		final Button avail = new Button("Check Availability");
		avail.getStyleClass().add(allowBooking ? "apple-secondary-btn" : "apple-primary-btn");
		avail.setPrefHeight(42);
		addButtonPressScale(avail);

		final String[] displayTimeRange = new String[] { "" };
		final Runnable checkInputsAndSlot = new Runnable() {
			@Override
			public void run() {
				booked = false;
				Sdate = "";
				time_slot = "";
				room_name = "";
				week_day = 0;
				displayTimeRange[0] = "";

				LocalDate date = datePicker.getValue();
				if (date == null || date.isBefore(LocalDate.now())) {
					setStatusBanner(statusBanner,
							date == null ? "Please select a date." : "Please select today or a future date.", "error");
					booked = true;
					return;
				}

				String selectedRoom = myComboBox1.getSelectionModel().getSelectedItem();
				if (selectedRoom == null || selectedRoom.trim().isEmpty()) {
					setStatusBanner(statusBanner, "Please select a room.", "error");
					booked = true;
					return;
				}

				int startMins = parseTime12ToMinutes(uStart.getText(), startAmPm.getValue());
				if (startMins < 0) {
					setStatusBanner(statusBanner,
							"Please enter a valid 12-hour start time in hh:mm format (e.g., 09:30 AM).", "error");
					booked = true;
					return;
				}
				if (date.equals(LocalDate.now())) {
					LocalTime nowTime = LocalTime.now();
					int nowMins = nowTime.getHour() * 60 + nowTime.getMinute();
					if (startMins <= nowMins) {
						setStatusBanner(statusBanner, "Start time for today must be in the future.", "error");
						booked = true;
						return;
					}
				}

				int endMins = parseTime12ToMinutes(uEnd.getText(), endAmPm.getValue());
				if (endMins < 0) {
					setStatusBanner(statusBanner,
							"Please enter a valid 12-hour end time in hh:mm format (e.g., 03:30 PM).", "error");
					booked = true;
					return;
				}
				if (endMins <= startMins) {
					setStatusBanner(statusBanner, "End time must be after start time.", "error");
					booked = true;
					return;
				}
				if (startMins < 540 || endMins > 1050) {
					setStatusBanner(statusBanner,
							"Bookings are allowed only between 9:00 AM and 5:30 PM.", "error");
					booked = true;
					return;
				}

				room_name = selectedRoom.trim();
				Sdate = date.format(dateFormatter);
				time_slot = formatTime24(startMins) + "-" + formatTime24(endMins);
				displayTimeRange[0] = formatTime12(startMins) + " - " + formatTime12(endMins);
				week_day = toWeekDay(date);
				booked = isSlotConflict(list, room_name, week_day, Sdate, startMins, endMins);
			}
		};

		avail.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent arg0) {
				checkInputsAndSlot.run();
				if (Sdate.isEmpty() || time_slot.isEmpty() || room_name.isEmpty()) {
					return;
				}
				if (booked) {
					setStatusBanner(statusBanner,
							"Room " + room_name + " is already booked during " + displayTimeRange[0] + " on " + Sdate + ".",
							"error");
				} else {
					setStatusBanner(statusBanner,
							"Room " + room_name + " is available for " + displayTimeRange[0] + " on " + Sdate + ".", "success");
				}
			}
		});

		FlowPane actionBar = new FlowPane(12, 10);
		actionBar.setAlignment(Pos.CENTER_RIGHT);
		avail.setMinWidth(Region.USE_PREF_SIZE);
		actionBar.getChildren().add(avail);

		if (allowBooking) {
			final Button booking = new Button(
					!user.equalsIgnoreCase("Student") && !user.startsWith("Student-") ? "Book Room" : "Send Request");
			booking.getStyleClass().add("apple-primary-btn");
			booking.setPrefHeight(42);
			booking.setMinWidth(Region.USE_PREF_SIZE);
			addButtonPressScale(booking);

			booking.setOnAction(new EventHandler<ActionEvent>() {
				@Override
				public void handle(ActionEvent arg0) {
					checkInputsAndSlot.run();
					if (Sdate.isEmpty() || time_slot.isEmpty() || room_name.isEmpty()) {
						return;
					}
					String roleForLimit = !currentOwnerRole.isEmpty() ? currentOwnerRole
							: (user.contains("Student") && !user.equalsIgnoreCase("Student Request") ? "Student"
									: (user.equalsIgnoreCase("Faculty") ? "Faculty" : "HOD"));
					String advErr = validateAdvanceBooking(datePicker.getValue(), room_name, roleForLimit);
					if (advErr != null) {
						setStatusBanner(statusBanner, advErr, "error");
						return;
					}
					if (booked) {
						setStatusBanner(statusBanner, "This slot is already booked. Please pick another time or room.",
								"error");
						return;
					}
					String purposeText = uPurpose.getText() == null ? "" : uPurpose.getText().trim();
					String audText = uAud.getText() == null ? "" : uAud.getText().trim();
					if (purposeText.isEmpty() || audText.isEmpty()) {
						setStatusBanner(statusBanner, "Please enter both Purpose and Target Audience.", "error");
						return;
					}

					Room room = new Room();
					room.setcourse(purposeText);
					room.setday(week_day);
					room.setdate(Sdate);
					room.settime(time_slot);
					room.setroom(room_name);
					room.setaudience(audText);
					room.setuser(user);
					room.setBookingId(UUID.randomUUID().toString());
					room.setOwnerEmail(currentOwnerEmail);

					if (user.equalsIgnoreCase("Admin") || user.equalsIgnoreCase("HOD")
							|| user.equalsIgnoreCase("Faculty") || user.startsWith("Faculty-")
							|| user.equalsIgnoreCase("Student Request")) {
						list.add(room);
						try {
							serialize_RoomBookedList(list);
							recordBookingHistory(room, currentOwnerEmail, roleForLimit, "Accepted");
							setStatusBanner(statusBanner,
									"Slot booked for " + room_name + " on " + Sdate + " (" + displayTimeRange[0] + ").",
									"success");
						} catch (IOException e) {
							e.printStackTrace();
							setStatusBanner(statusBanner, "Failed to save booking.", "error");
						}
					} else if (user.contains("Student")) {
						room_req.add(room);
						try {
							serialize_RoomReq(room_req);
							recordBookingHistory(room, currentOwnerEmail, "Student", "Pending");
							setStatusBanner(statusBanner,
									"Room request sent to HOD for " + room_name + " on " + Sdate + ".", "success");
						} catch (IOException e) {
							e.printStackTrace();
							setStatusBanner(statusBanner, "Failed to send request.", "error");
						}
					}
				}
			});
			actionBar.getChildren().add(booking);
		}

		booked = false;
		card.getChildren().addAll(headingBox, form, statusBanner, actionBar);
		window.getChildren().setAll(card);
		if (window instanceof StackPane) {
			StackPane.setAlignment(card, Pos.TOP_LEFT);
		}
		animateEntrance(card);
	}

	private static VBox labeledControl(String labelText, javafx.scene.Node control) {
		Label lbl = new Label(labelText);
		lbl.getStyleClass().add("apple-field-label");
		return new VBox(6, lbl, control);
	}

	/**
	 * Book room.
	 *
	 * @param window     the window
	 * @param masterpane the masterpane
	 * @param user       the user
	 */
	public synchronized void book_room(final Pane window, final Pane masterpane, final String user) {
		renderRoomPanel(window, user, true);
	}

	/**
	 * Avail room.
	 *
	 * @param window     the window
	 * @param masterpane the masterpane
	 */
	public synchronized void avail_room(final Pane window, final Pane masterpane) {
		renderRoomPanel(window, "", false);
	}

	/**
	 * Logout.
	 *
	 * @param primaryStage the primary stage
	 * @param window       the window
	 * @param masterpane   the masterpane
	 */
	public void logout(final Stage primaryStage, final Pane window, final Pane masterpane) {
		logout(primaryStage, window, masterpane, null);
	}

	public void logout(final Stage primaryStage, final Pane window, final Pane masterpane, final Runnable onCancel) {
		VBox card = new VBox(18);
		card.setMaxWidth(440);
		card.setMaxHeight(Region.USE_PREF_SIZE);
		card.setPadding(new Insets(32, 36, 32, 36));
		card.setAlignment(Pos.CENTER);
		card.getStyleClass().add("apple-card");

		Label title = new Label("Sign Out?");
		title.getStyleClass().add("apple-title-lg");

		Label desc = new Label("Are you sure you want to sign out and return to the portal home screen?");
		desc.getStyleClass().add("apple-subtitle");
		desc.setWrapText(true);
		desc.setAlignment(Pos.CENTER);

		Button no = new Button("Cancel");
		no.getStyleClass().add("apple-secondary-btn");
		no.setPrefWidth(130);
		no.setPrefHeight(42);
		addButtonPressScale(no);

		Button yes = new Button("Sign Out");
		yes.getStyleClass().add("apple-danger-btn");
		yes.setPrefWidth(130);
		yes.setPrefHeight(42);
		addButtonPressScale(yes);

		yes.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent arg0) {
				try {
					MainPage(primaryStage);
				} catch (FileNotFoundException e) {
					e.printStackTrace();
				}
			}
		});

		no.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent arg0) {
				if (onCancel != null) {
					onCancel.run();
				} else {
					window.getChildren().clear();
				}
			}
		});

		HBox btnRow = new HBox(12, no, yes);
		btnRow.setAlignment(Pos.CENTER);
		btnRow.setPadding(new Insets(6, 0, 0, 0));

		card.getChildren().addAll(title, desc, btnRow);
		window.getChildren().setAll(card);
		if (window instanceof StackPane) {
			StackPane.setAlignment(card, Pos.CENTER);
		}
		animateEntrance(card);
	}

	/**
	 * Serialize room booked list.
	 *
	 * @param room_list the room list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_RoomBookedList(List<Room> room_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/RoomBookedList"));
			outFile.writeObject(room_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Deserialize room booked list.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Room> deserialize_RoomBookedList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/RoomBookedList"));
			List<Room> list = new ArrayList<Room>();
			list = (List<Room>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Serialize room req.
	 *
	 * @param room_list the room list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_RoomReq(List<Room> room_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/RoomRequestList"));
			outFile.writeObject(room_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Deserialize room req.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Room> deserialize_RoomReq() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		File f = new File("./src/RoomRequestList");
		try {
			if (!f.exists()) {
				return new ArrayList<Room>();
			}
			inFile = new ObjectInputStream(new FileInputStream("./src/RoomRequestList"));
			List<Room> list = new ArrayList<Room>();
			list = (List<Room>) inFile.readObject();
			return list;
		} finally {
			if (inFile != null)
				inFile.close();
		}
	}
	public static synchronized void serialize_BookingHistory(List<BookingRecord> history) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/BookingHistoryList"));
			outFile.writeObject(history);
		} finally {
			if (outFile != null)
				outFile.close();
		}
	}

	@SuppressWarnings("unchecked")
	public static synchronized List<BookingRecord> deserialize_BookingHistory() {
		File f = new File("./src/BookingHistoryList");
		if (!f.exists()) {
			return new ArrayList<BookingRecord>();
		}
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream(f));
			List<BookingRecord> hist = (List<BookingRecord>) inFile.readObject();
			return hist != null ? hist : new ArrayList<BookingRecord>();
		} catch (Exception e) {
			return new ArrayList<BookingRecord>();
		} finally {
			if (inFile != null) {
				try {
					inFile.close();
				} catch (IOException ignored) {
				}
			}
		}
	}

	public static synchronized void recordBookingHistory(Room r, String ownerEmail, String ownerRole, String status) {
		List<BookingRecord> history = deserialize_BookingHistory();
		BookingRecord rec = new BookingRecord();
		if (r.getBookingId() == null || r.getBookingId().isEmpty()) {
			r.setBookingId(UUID.randomUUID().toString());
		}
		rec.id = r.getBookingId();
		rec.ownerEmail = safeStr(ownerEmail).trim().toLowerCase();
		if (rec.ownerEmail.isEmpty()) {
			rec.ownerEmail = safeStr(r.getOwnerEmail()).trim().toLowerCase();
		}
		rec.ownerRole = safeStr(ownerRole);
		rec.room = safeStr(r.getRoom());
		rec.purpose = safeStr(r.getcourse());
		rec.audience = safeStr(r.getAudience());
		rec.slotDate = safeStr(r.getdate());
		rec.timeSlot = safeStr(r.gettime());
		rec.status = status;
		String todayStr = LocalDate.now().toString();
		rec.bookedOnDate = todayStr;
		rec.updatedOnDate = todayStr;
		rec.displayUser = safeStr(r.getUser());
		history.add(rec);
		try {
			serialize_BookingHistory(history);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static synchronized void updateBookingHistoryStatus(Room r, String newStatus) {
		if (r == null)
			return;
		List<BookingRecord> history = deserialize_BookingHistory();
		String todayStr = LocalDate.now().toString();
		boolean updated = false;
		for (int i = history.size() - 1; i >= 0; i--) {
			BookingRecord rec = history.get(i);
			boolean idMatch = r.getBookingId() != null && !r.getBookingId().isEmpty()
					&& r.getBookingId().equals(rec.id);
			boolean tupleMatch = safeStr(rec.room).equals(safeStr(r.getRoom()))
					&& safeStr(rec.slotDate).equals(safeStr(r.getdate()))
					&& safeStr(rec.timeSlot).equals(safeStr(r.gettime()))
					&& safeStr(rec.purpose).equals(safeStr(r.getcourse()));
			if (idMatch || tupleMatch) {
				rec.status = newStatus;
				rec.updatedOnDate = todayStr;
				updated = true;
				break;
			}
		}
		if (!updated) {
			BookingRecord rec = new BookingRecord();
			rec.id = r.getBookingId() != null ? r.getBookingId() : UUID.randomUUID().toString();
			rec.ownerEmail = safeStr(r.getOwnerEmail()).trim().toLowerCase();
			rec.ownerRole = safeStr(r.getUser()).contains("Student") ? "Student" : "Staff";
			rec.room = safeStr(r.getRoom());
			rec.purpose = safeStr(r.getcourse());
			rec.audience = safeStr(r.getAudience());
			rec.slotDate = safeStr(r.getdate());
			rec.timeSlot = safeStr(r.gettime());
			rec.status = newStatus;
			rec.bookedOnDate = todayStr;
			rec.updatedOnDate = todayStr;
			rec.displayUser = safeStr(r.getUser());
			history.add(rec);
		}
		try {
			serialize_BookingHistory(history);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private static boolean belongsToUser(BookingRecord rec, Profile p) {
		if (p == null)
			return false;
		String email = safeStr(p.getemail()).trim().toLowerCase();
		if (!email.isEmpty() && !rec.ownerEmail.isEmpty()) {
			return email.equals(rec.ownerEmail);
		}
		String roll = safeStr(p.getrollno()).trim();
		String name = safeStr(p.getname()).trim();
		if (!roll.isEmpty() && safeStr(rec.displayUser).contains(roll))
			return true;
		return !name.isEmpty() && safeStr(rec.displayUser).contains(name);
	}

	public static List<BookingRecord> getBookingsForUserToday(Profile p) {
		List<BookingRecord> all = deserialize_BookingHistory();
		List<BookingRecord> out = new ArrayList<BookingRecord>();
		String todayIso = LocalDate.now().toString();
		String todayDmy = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
		for (int i = all.size() - 1; i >= 0; i--) {
			BookingRecord rec = all.get(i);
			if (!belongsToUser(rec, p))
				continue;
			if (todayDmy.equals(rec.slotDate) || todayIso.equals(rec.bookedOnDate)
					|| todayIso.equals(rec.updatedOnDate)) {
				out.add(rec);
			}
		}
		return out;
	}

	public static List<BookingRecord> getBookingsHistoryPastMonth(Profile p) {
		List<BookingRecord> all = deserialize_BookingHistory();
		List<BookingRecord> out = new ArrayList<BookingRecord>();
		LocalDate cutoff = LocalDate.now().minusMonths(1);
		for (int i = all.size() - 1; i >= 0; i--) {
			BookingRecord rec = all.get(i);
			if (!belongsToUser(rec, p))
				continue;
			LocalDate actionDate = null;
			try {
				if (rec.bookedOnDate != null && !rec.bookedOnDate.isEmpty()) {
					actionDate = LocalDate.parse(rec.bookedOnDate);
				}
			} catch (Exception ignored) {
			}
			if (actionDate == null || !actionDate.isBefore(cutoff)) {
				out.add(rec);
			}
		}
		return out;
	}
}

/**
 * The Class Profile.
 */
class Profile implements Serializable {
	private static final long serialVersionUID = -2907663656036125613L;

	/** The name. */
	private String name, email_id, password, user_type, program, branch, roll_no, id_no;

	public void setidno(String id) {
		id_no = id;
	}

	public String getidno() {
		return id_no;
	}

	/**
	 * Sets the name.
	 *
	 * @param _name the new name
	 */
	public void setname(String _name) {
		name = _name;
	}

	/**
	 * Sets the email.
	 *
	 * @param _email the new email
	 */
	public void setemail(String _email) {
		email_id = _email;
	}

	/**
	 * Sets the password.
	 *
	 * @param pwd the new password
	 */
	public void setpassword(String pwd) {
		password = pwd;
	}

	/**
	 * Sets the usertype.
	 *
	 * @param type the new usertype
	 */
	public void setusertype(String type) {
		user_type = type;
	}

	/**
	 * Sets the program.
	 *
	 * @param prog the new program
	 */
	public void setprogram(String prog) {
		program = prog;
	}

	/**
	 * Sets the branch.
	 *
	 * @param b the new branch
	 */
	public void setbranch(String b) {
		branch = b;
	}

	/**
	 * Sets the rollno.
	 *
	 * @param roll the new rollno
	 */
	public void setrollno(String roll) {
		roll_no = roll;
	}

	/**
	 * Gets the name.
	 *
	 * @return the name
	 */
	public String getname() {
		return name;
	}

	/**
	 * Gets the email.
	 *
	 * @return the email
	 */
	public String getemail() {
		return email_id;
	}

	/**
	 * Gets the password.
	 *
	 * @return the password
	 */
	public String getpassword() {
		return password;
	}

	/**
	 * Gets the usertype.
	 *
	 * @return the usertype
	 */
	public String getusertype() {
		return user_type;
	}

	/**
	 * Gets the program.
	 *
	 * @return the program
	 */
	public String getprogram() {
		return program;
	}

	/**
	 * Gets the branch.
	 *
	 * @return the branch
	 */
	public String getbranch() {
		return branch;
	}

	/**
	 * Gets the rollno.
	 *
	 * @return the rollno
	 */
	public String getrollno() {
		return roll_no;
	}
}

/**
 * The Class Admin.
 */
class Admin extends User {
	private static final long serialVersionUID = 8058338397426034705L;

	/** The profile. */
	private Profile profile;

	/** The list. */
	private transient List<Room> list;

	/** The loggedout. */
	private transient int loggedout;

	/**
	 * Instantiates a new admin.
	 */
	public Admin() {
		profile = new Profile();
		list = new ArrayList<Room>();
	}

	/**
	 * Start.
	 *
	 * @param primaryStage the primary stage
	 * @param admin_list   the admin list
	 * @throws Exception the exception
	 */
	@SuppressWarnings("unchecked")
	public void start(final Stage primaryStage, final List<Admin> admin_list) throws Exception {
		loggedout = -1;
		currentOwnerEmail = profile.getemail();
		currentOwnerRole = "HOD";
		final Button prof = createSidebarButton("My Profile", "./Images/profile1.png");
		final Button book = createSidebarButton("Book Room", "./Images/book.png");
		final Button check = createSidebarButton("Room Availability", "./Images/check1.png");
		final Button request = createSidebarButton("View Requests", "./Images/request1.png");
		final Button logout = createSidebarButton("Sign Out", "./Images/logout1.png");

		final DashboardShell shell = createDashboardShell(profile, "HOD",
				new Button[] { prof, book, check, request }, logout);
		final StackPane window = shell.contentPane;

		prof.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(prof, "My Profile", "Account details & past 1 month history for " + profile.getname());
				shell.setContent(createProfileWithHistory(getProfile(), false));
			}
		});

		book.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(book, "Book Room", "Reserve an available classroom or lecture hall");
				book_room(window, shell.root, "HOD");
			}
		});

		check.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(check, "Room Availability", "Check timetable and event conflicts");
				avail_room(window, shell.root);
			}
		});

		request.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(request, "View Requests",
						"Approve or cancel pending student requests and manage booked rooms");

				try {
					room_req = deserialize_RoomReq();
					list = deserialize_RoomBookedList();
				} catch (ClassNotFoundException | IOException e1) {
					e1.printStackTrace();
				}
				if (room_req == null)
					room_req = new ArrayList<Room>();
				if (list == null)
					list = new ArrayList<Room>();

				LocalDate nowDate = LocalDate.now();
				boolean expiredRemoved = false;
				DateTimeFormatter reqFmt = DateTimeFormatter.ofPattern("dd-MM-yyyy");
				for (int i = room_req.size() - 1; i >= 0; i--) {
					String rdate = room_req.get(i).getdate();
					if (rdate != null && !rdate.trim().isEmpty()) {
						try {
							LocalDate parsedReqDate = LocalDate.parse(rdate.trim(), reqFmt);
							if (nowDate.isAfter(parsedReqDate.plusDays(5))) {
								room_req.remove(i);
								expiredRemoved = true;
							}
						} catch (Exception ignored) {
						}
					}
				}
				if (expiredRemoved) {
					try {
						serialize_RoomReq(room_req);
					} catch (IOException e1) {
						e1.printStackTrace();
					}
				}

				// 1. Pending Student Requests Table
				final TableView<MyInfo> reqTable = new TableView<MyInfo>();
				reqTable.setEditable(true);
				styleTable(reqTable);
				reqTable.setPrefHeight(260);
				reqTable.setPlaceholder(new Label("No pending student room requests."));

				final List<MyInfo> reqData = new ArrayList<MyInfo>();
				TableColumn<MyInfo, String> roomCol = new TableColumn<MyInfo, String>("Room");
				roomCol.setMaxWidth(120);
				roomCol.setMinWidth(90);
				roomCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("name"));

				TableColumn<MyInfo, String> purpCol = new TableColumn<MyInfo, String>("Purpose");
				purpCol.setMinWidth(200);
				purpCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("purpose"));

				TableColumn<MyInfo, String> timeCol = new TableColumn<MyInfo, String>("Requested Slot");
				timeCol.setMinWidth(200);
				timeCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("time"));

				TableColumn<MyInfo, String> reqByCol = new TableColumn<MyInfo, String>("Requested By");
				reqByCol.setMinWidth(150);
				reqByCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("book"));

				TableColumn<MyInfo, Boolean> selectReqCol = new TableColumn<MyInfo, Boolean>("Select");
				selectReqCol.setMaxWidth(90);
				selectReqCol.setMinWidth(75);
				selectReqCol.setCellValueFactory(new PropertyValueFactory<MyInfo, Boolean>("checked"));
				selectReqCol.setCellFactory(
						CheckBoxTableCell.forTableColumn(new Callback<Integer, ObservableValue<Boolean>>() {
							@Override
							public ObservableValue<Boolean> call(Integer param) {
								return reqData.get(param).checkedProperty();
							}
						}));
				selectReqCol.setEditable(true);
				reqTable.getColumns().addAll(roomCol, purpCol, timeCol, reqByCol, selectReqCol);

				// 2. Booked Rooms Table (for cancelling approved/direct bookings)
				final TableView<MyInfo> bookedTable = new TableView<MyInfo>();
				bookedTable.setEditable(true);
				styleTable(bookedTable);
				bookedTable.setPrefHeight(260);
				bookedTable.setPlaceholder(new Label("No active room bookings."));

				final List<MyInfo> bookedData = new ArrayList<MyInfo>();
				TableColumn<MyInfo, String> bRoomCol = new TableColumn<MyInfo, String>("Room");
				bRoomCol.setMaxWidth(120);
				bRoomCol.setMinWidth(90);
				bRoomCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("name"));

				TableColumn<MyInfo, String> bPurpCol = new TableColumn<MyInfo, String>("Purpose / Course");
				bPurpCol.setMinWidth(200);
				bPurpCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("purpose"));

				TableColumn<MyInfo, String> bTimeCol = new TableColumn<MyInfo, String>("Schedule");
				bTimeCol.setMinWidth(200);
				bTimeCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("time"));

				TableColumn<MyInfo, String> bByCol = new TableColumn<MyInfo, String>("Booked By");
				bByCol.setMinWidth(150);
				bByCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("book"));

				TableColumn<MyInfo, Boolean> bCancelCol = new TableColumn<MyInfo, Boolean>("Cancel");
				bCancelCol.setMaxWidth(90);
				bCancelCol.setMinWidth(75);
				bCancelCol.setCellValueFactory(new PropertyValueFactory<MyInfo, Boolean>("checked"));
				bCancelCol.setCellFactory(
						CheckBoxTableCell.forTableColumn(new Callback<Integer, ObservableValue<Boolean>>() {
							@Override
							public ObservableValue<Boolean> call(Integer param) {
								if ("As Per TimeTable".equals(bookedData.get(param).getBook()))
									bookedData.get(param).setChecked(false);
								return bookedData.get(param).checkedProperty();
							}
						}));
				bCancelCol.setEditable(true);
				bookedTable.getColumns().addAll(bRoomCol, bPurpCol, bTimeCol, bByCol, bCancelCol);

				final Runnable refreshTables = new Runnable() {
					@Override
					public void run() {
						reqData.clear();
						for (int i = 0; i < room_req.size(); i++) {
							Room r = room_req.get(i);
							reqData.add(new MyInfo(r.getRoom(), r.getcourse(),
									formatDayLabel(r.getDay()) + " · " + r.getdate() + " · " + r.gettime(),
									r.getUser()));
						}
						reqTable.setItems(FXCollections.observableArrayList(reqData));

						bookedData.clear();
						for (int i = 0; i < list.size(); i++) {
							Room r = list.get(i);
							if (r.getdate() != null)
								bookedData.add(new MyInfo(r.getRoom(), r.getcourse(),
										formatDayLabel(r.getDay()) + " · " + r.getdate() + " · " + r.gettime(),
										r.getUser()));
							else
								bookedData.add(new MyInfo(r.getRoom(), r.getcourse(),
										formatDayLabel(r.getDay()) + " · " + r.gettime(), "As Per TimeTable"));
						}
						bookedTable.setItems(FXCollections.observableArrayList(bookedData));
					}
				};
				refreshTables.run();

				final Label reqStatus = new Label();
				reqStatus.setVisible(false);
				reqStatus.managedProperty().bind(reqStatus.visibleProperty());

				final Button cancelReqBtn = new Button("Cancel Request");
				cancelReqBtn.getStyleClass().add("apple-danger-btn");
				cancelReqBtn.setMinWidth(Region.USE_PREF_SIZE);
				addButtonPressScale(cancelReqBtn);

				final Button acceptReqBtn = new Button("Accept Selected");
				acceptReqBtn.getStyleClass().add("apple-success-btn");
				acceptReqBtn.setMinWidth(Region.USE_PREF_SIZE);
				addButtonPressScale(acceptReqBtn);

				cancelReqBtn.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent ev) {
						int cancelled = 0;
						for (int i = reqData.size() - 1; i >= 0; i--) {
							if (reqData.get(i).isChecked()) {
								Room removed = room_req.remove(i);
								updateBookingHistoryStatus(removed, "Cancelled");
								cancelled++;
							}
						}
						if (cancelled == 0) {
							setStatusBanner(reqStatus, "Tick one or more requests to cancel.", "info");
							return;
						}
						try {
							serialize_RoomReq(room_req);
							refreshTables.run();
							setStatusBanner(reqStatus, "Cancelled " + cancelled + " student request(s).", "success");
						} catch (IOException e1) {
							e1.printStackTrace();
						}
					}
				});

				acceptReqBtn.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent ev) {
						int accepted = 0;
						for (int i = reqData.size() - 1; i >= 0; i--) {
							if (reqData.get(i).isChecked()) {
								Room src = room_req.get(i);
								Room room = new Room();
								room.setcourse(src.getcourse());
								room.setday(src.getDay());
								room.setdate(src.getdate());
								room.settime(src.gettime());
								room.setroom(src.getRoom());
								room.setaudience(src.getAudience());
								room.setuser(src.getUser());
								room.setBookingId(src.getBookingId());
								room.setOwnerEmail(src.getOwnerEmail());
								list.add(room);
								room_req.remove(i);
								updateBookingHistoryStatus(room, "Accepted");
								accepted++;
							}
						}
						if (accepted == 0) {
							setStatusBanner(reqStatus, "Tick one or more requests to approve.", "info");
							return;
						}
						try {
							serialize_RoomReq(room_req);
							serialize_RoomBookedList(list);
							refreshTables.run();
							setStatusBanner(reqStatus, "Approved " + accepted + " room request(s).", "success");
						} catch (IOException e1) {
							e1.printStackTrace();
						}
					}
				});

				FlowPane reqFooter = new FlowPane(10, 10);
				reqFooter.setAlignment(Pos.CENTER_RIGHT);
				reqStatus.setWrapText(true);
				reqFooter.getChildren().addAll(reqStatus, cancelReqBtn, acceptReqBtn);

				final Label bookedStatus = new Label();
				bookedStatus.setVisible(false);
				bookedStatus.managedProperty().bind(bookedStatus.visibleProperty());

				final Button cancelBookBtn = new Button("Cancel Booking");
				cancelBookBtn.getStyleClass().add("apple-danger-btn");
				addButtonPressScale(cancelBookBtn);

				cancelBookBtn.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent ev) {
						int removedCount = 0;
						for (int i = bookedData.size() - 1; i >= 0; i--) {
							if (bookedData.get(i).isChecked() && !"As Per TimeTable".equals(bookedData.get(i).getBook())) {
								Room removed = list.remove(i);
								updateBookingHistoryStatus(removed, "Cancelled");
								removedCount++;
							}
						}
						if (removedCount == 0) {
							setStatusBanner(bookedStatus, "Select one or more bookings to cancel.", "info");
							return;
						}
						try {
							serialize_RoomBookedList(list);
							refreshTables.run();
							setStatusBanner(bookedStatus, "Cancelled " + removedCount + " booking(s).", "success");
						} catch (IOException e1) {
							e1.printStackTrace();
						}
					}
				});

				FlowPane bookedFooter = createResponsiveFooter(bookedStatus, cancelBookBtn);

				VBox reqCard = createTableCard("Pending Student Requests",
						"Accept or cancel student requests (expired requests older than 5 days are cleared).",
						reqTable, reqFooter);
				VBox bookedCard = createTableCard("Booked Rooms",
						"Manage active bookings and cancel confirmed slots here.",
						bookedTable, bookedFooter);

				VBox combined = new VBox(18, reqCard, bookedCard);
				shell.setContent(combined);
			}
		});

		logout.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(logout, "Sign Out", "Confirm session exit");
				logout(primaryStage, window, shell.root, new Runnable() {
					@Override
					public void run() {
						prof.fire();
					}
				});
				loggedout = 0;
				if (loggedout == 0) {
					for (Admin ad : admin_list) {
						if (ad.getProfile().getemail().equalsIgnoreCase(getProfile().getemail())
								&& ad.getProfile().getpassword().equals(getProfile().getpassword())) {
							admin_list.remove(ad);
							break;
						}
					}
					try {
						update(admin_list);
					} catch (IOException e1) {
						e1.printStackTrace();
					}
				}
			}
		});

		setAppleScene(primaryStage, shell.root, "Classroom Booking Portal | HOD | " + profile.getname());
		prof.fire();
	}

	/**
	 * Sets the profile.
	 *
	 * @param name     the name
	 * @param email    the email
	 * @param password the password
	 * @param usertype the usertype
	 */
	public void set_Profile(String name, String email, String password, String usertype) {
		set_Profile(name, email, password, usertype, null);
	}

	public void set_Profile(String name, String email, String password, String usertype, String idNo) {
		profile.setname(name);
		profile.setemail(email);
		profile.setpassword(password);
		profile.setusertype(usertype);
		profile.setidno(idNo);
	}

	/**
	 * Gets the profile.
	 *
	 * @return the profile
	 */
	public Profile getProfile() {
		return profile;
	}

	/**
	 * Update.
	 *
	 * @param admin_list the admin list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public void update(List<Admin> admin_list) throws IOException {
		admin_list.add(this);
		serialize_Adminlist(admin_list);
	}

	/**
	 * Serialize adminlist.
	 *
	 * @param adminlist the adminlist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Adminlist(List<Admin> adminlist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/AdminList"));
			outFile.writeObject(adminlist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * The Class MyInfo.
	 */
	public static class MyInfo {

		/** The rname. */
		private SimpleStringProperty rname, purp, time, book;

		/** The checked. */
		private SimpleBooleanProperty checked;

		/**
		 * Instantiates a new my info.
		 *
		 * @param name the name
		 * @param p    the p
		 * @param t    the t
		 * @param b    the b
		 */
		MyInfo(String name, String p, String t, String b) {
			rname = new SimpleStringProperty(name);
			purp = new SimpleStringProperty(p);
			time = new SimpleStringProperty(t);
			book = new SimpleStringProperty(b);
			checked = new SimpleBooleanProperty(false);
		}

		/**
		 * Gets the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return rname.get();
		}

		/**
		 * Gets the purpose.
		 *
		 * @return the purpose
		 */
		public String getPurpose() {
			return purp.get();
		}

		/**
		 * Gets the time.
		 *
		 * @return the time
		 */
		public String getTime() {
			return time.get();
		}

		/**
		 * Gets the book.
		 *
		 * @return the book
		 */
		public String getBook() {
			return book.get();
		}

		/**
		 * Checks if is checked.
		 *
		 * @return true, if is checked
		 */
		public boolean isChecked() {
			return checked.get();
		}

		/**
		 * Checked property.
		 *
		 * @return the boolean property
		 */
		public BooleanProperty checkedProperty() {
			return checked;
		}

		/**
		 * Sets the checked.
		 *
		 * @param checked the new checked
		 */
		public void setChecked(boolean checked) {
			this.checked.set(checked);
		}
	}
}

/**
 * The Class Faculty.
 */
class Faculty extends User {
	private static final long serialVersionUID = -1964572845940696351L;

	/** The profile. */
	private Profile profile;

	/** The list. */
	private transient List<Room> list;

	/** The courses. */
	private List<Course> courses;

	/** The loggedout. */
	private transient int loggedout;

	/**
	 * Instantiates a new faculty.
	 */
	public Faculty() {
		profile = new Profile();
		list = new ArrayList<Room>();
		courses = new ArrayList<Course>();
	}

	/**
	 * Start.
	 *
	 * @param primaryStage the primary stage
	 * @param faculty_list the faculty list
	 * @throws Exception the exception
	 */
	@SuppressWarnings("unchecked")
	public void start(final Stage primaryStage, final List<Faculty> faculty_list) throws Exception {
		loggedout = 0;
		currentOwnerEmail = profile.getemail();
		currentOwnerRole = "Faculty";
		final Button prof = createSidebarButton("My Profile", "./Images/profile1.png");
		final Button book = createSidebarButton("Book Room", "./Images/book.png");
		final Button check = createSidebarButton("Room Availability", "./Images/check1.png");
		final Button myBookings = createSidebarButton("My Bookings", "./Images/event.png");
		final Button cancel = createSidebarButton("Cancel Booking", "./Images/cancel.png");
		final Button course = createSidebarButton("My Courses", "./Images/course.png");
		final Button logout = createSidebarButton("Sign Out", "./Images/logout1.png");

		final DashboardShell shell = createDashboardShell(profile, "Faculty",
				new Button[] { prof, book, check, myBookings, cancel, course }, logout);
		final StackPane window = shell.contentPane;

		prof.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(prof, "My Profile", "Account details & past 1 month history for " + profile.getname());
				shell.setContent(createProfileWithHistory(getProfile(), false));
			}
		});

		book.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(book, "Book Room", "Reserve an available classroom or lecture hall");
				book_room(window, shell.root, "Faculty-" + profile.getname());
			}
		});

		check.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(check, "Room Availability", "Check timetable and event conflicts");
				avail_room(window, shell.root);
			}
		});

		myBookings.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(myBookings, "My Bookings", "Today's bookings (accepted and cancelled)");
				shell.setContent(createBookingsHistoryNode(getProfile(), true, "Today's Bookings",
						"All bookings scheduled or updated today"));
			}
		});

		cancel.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(cancel, "Cancel Booking",
						"Select booked slots to cancel (timetable slots are protected)");
				final TableView<MyInfo> table = new TableView<MyInfo>();
				table.setEditable(true);
				styleTable(table);

				try {
					list = deserialize_RoomBookedList();
				} catch (ClassNotFoundException | IOException e1) {
					e1.printStackTrace();
					if (list == null)
						list = new ArrayList<Room>();
				}

				final List<MyInfo> data = new ArrayList<MyInfo>();
				for (int i = 0; i < list.size(); i++) {
					Room r = list.get(i);
					if (r.getdate() != null)
						data.add(new MyInfo(r.getRoom(), r.getcourse(),
								formatDayLabel(r.getDay()) + " · " + r.getdate() + " · " + r.gettime(), r.getUser()));
					else
						data.add(new MyInfo(r.getRoom(), r.getcourse(),
								formatDayLabel(r.getDay()) + " · " + r.gettime(), "As Per TimeTable"));
				}

				TableColumn<MyInfo, String> roomCol = new TableColumn<MyInfo, String>("Room");
				roomCol.setMaxWidth(120);
				roomCol.setMinWidth(90);
				roomCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("name"));

				TableColumn<MyInfo, String> purpCol = new TableColumn<MyInfo, String>("Purpose / Course");
				purpCol.setMinWidth(220);
				purpCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("purpose"));

				TableColumn<MyInfo, String> timeCol = new TableColumn<MyInfo, String>("Schedule");
				timeCol.setMinWidth(220);
				timeCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("time"));

				TableColumn<MyInfo, String> bookByCol = new TableColumn<MyInfo, String>("Booked By");
				bookByCol.setMinWidth(150);
				bookByCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("book"));

				TableColumn<MyInfo, Boolean> cancelCol = new TableColumn<MyInfo, Boolean>("Cancel");
				cancelCol.setMaxWidth(95);
				cancelCol.setMinWidth(80);
				cancelCol.setCellValueFactory(new PropertyValueFactory<MyInfo, Boolean>("checked"));
				cancelCol.setCellFactory(
						CheckBoxTableCell.forTableColumn(new Callback<Integer, ObservableValue<Boolean>>() {
							@Override
							public ObservableValue<Boolean> call(Integer param) {
								if ("As Per TimeTable".equals(data.get(param).getBook()))
									data.get(param).setChecked(false);
								return data.get(param).checkedProperty();
							}
						}));
				cancelCol.setEditable(true);
				table.getColumns().addAll(roomCol, purpCol, timeCol, bookByCol, cancelCol);
				table.setItems(FXCollections.observableArrayList(data));

				final Label statusBanner = new Label();
				statusBanner.setVisible(false);
				statusBanner.managedProperty().bind(statusBanner.visibleProperty());

				final Button can = new Button("Cancel Selected");
				can.getStyleClass().add("apple-danger-btn");
				addButtonPressScale(can);

				can.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent ev) {
						int removedCount = 0;
						for (int i = data.size() - 1; i >= 0; i--) {
							if (data.get(i).isChecked() && !"As Per TimeTable".equals(data.get(i).getBook())) {
								Room removed = list.remove(i);
								updateBookingHistoryStatus(removed, "Cancelled");
								removedCount++;
							}
						}
						if (removedCount == 0) {
							setStatusBanner(statusBanner, "Select one or more non-timetable bookings to cancel.",
									"info");
							return;
						}
						data.clear();
						for (int i = 0; i < list.size(); i++) {
							Room r = list.get(i);
							if (r.getdate() != null)
								data.add(new MyInfo(r.getRoom(), r.getcourse(),
										formatDayLabel(r.getDay()) + " · " + r.getdate() + " · " + r.gettime(),
										r.getUser()));
							else
								data.add(new MyInfo(r.getRoom(), r.getcourse(),
										formatDayLabel(r.getDay()) + " · " + r.gettime(), "As Per TimeTable"));
						}
						table.setItems(FXCollections.observableArrayList(data));
						try {
							serialize_RoomBookedList(list);
							setStatusBanner(statusBanner, "Cancelled " + removedCount + " booking(s).", "success");
						} catch (IOException e1) {
							e1.printStackTrace();
						}
					}
				});

				FlowPane footer = createResponsiveFooter(statusBanner, can);

				shell.setContent(createTableCard("All Room Bookings",
						"Uncheck or check custom bookings below to cancel them.", table, footer));
			}
		});

		course.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(course, "My Courses", "Courses assigned to " + getProfile().getname());
				final TableView<MyCourse> table = new TableView<MyCourse>();
				styleTable(table);

				try {
					courses = course1.deserialize();
				} catch (ClassNotFoundException | IOException e1) {
					e1.printStackTrace();
					if (courses == null)
						courses = new ArrayList<Course>();
				}
				final List<MyCourse> data = new ArrayList<MyCourse>();
				for (int i = 0; i < courses.size(); i++) {
					if (courses.get(i).getInstructor().equalsIgnoreCase(getProfile().getname())) {
						StringBuilder time_slot = new StringBuilder();
						StringBuilder rooms = new StringBuilder();
						for (int j = 0; j < courses.get(i).getRoomList().size(); j++) {
							Room r = courses.get(i).getRoomList().get(j);
							time_slot.append(formatDayLabel(r.getDay())).append(" · ").append(r.gettime()).append("\n");
							rooms.append(r.getRoom()).append("\n");
						}
						data.add(new MyCourse(courses.get(i).getcourse(), time_slot.toString().trim(),
								rooms.toString().trim()));
					}
				}

				TableColumn<MyCourse, String> nameCol = new TableColumn<MyCourse, String>("Course");
				nameCol.setMinWidth(240);
				nameCol.setCellValueFactory(new PropertyValueFactory<MyCourse, String>("name"));
				setWrappedColumn(nameCol);

				TableColumn<MyCourse, String> slotCol = new TableColumn<MyCourse, String>("Time Slots");
				slotCol.setMinWidth(260);
				slotCol.setCellValueFactory(new PropertyValueFactory<MyCourse, String>("time"));
				setWrappedColumn(slotCol);

				TableColumn<MyCourse, String> roomCol = new TableColumn<MyCourse, String>("Rooms");
				roomCol.setMinWidth(140);
				roomCol.setCellValueFactory(new PropertyValueFactory<MyCourse, String>("room"));
				setWrappedColumn(roomCol);

				table.getColumns().addAll(nameCol, slotCol, roomCol);
				table.setItems(FXCollections.observableArrayList(data));

				shell.setContent(createTableCard("Teaching Schedule",
						"Courses matching instructor name: " + getProfile().getname(), table, null));
			}
		});

		logout.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(logout, "Sign Out", "Confirm session exit");
				logout(primaryStage, window, shell.root, new Runnable() {
					@Override
					public void run() {
						prof.fire();
					}
				});
				loggedout = 0;
				if (loggedout == 0) {
					for (Faculty fac : faculty_list) {
						if (fac.getProfile().getemail().equalsIgnoreCase(getProfile().getemail())
								&& fac.getProfile().getpassword().equals(getProfile().getpassword())) {
							faculty_list.remove(fac);
							break;
						}
					}
					try {
						update(faculty_list);
					} catch (IOException e1) {
						e1.printStackTrace();
					}
				}
			}
		});

		setAppleScene(primaryStage, shell.root, "Classroom Booking Portal | Faculty | " + profile.getname());
		prof.fire();
	}

	/**
	 * Sets the profile.
	 *
	 * @param name     the name
	 * @param email    the email
	 * @param password the password
	 * @param usertype the usertype
	 */
	public void set_Profile(String name, String email, String password, String usertype) {
		set_Profile(name, email, password, usertype, null);
	}

	public void set_Profile(String name, String email, String password, String usertype, String idNo) {
		profile.setname(name);
		profile.setemail(email);
		profile.setpassword(password);
		profile.setusertype(usertype);
		profile.setidno(idNo);
	}

	/**
	 * Gets the profile.
	 *
	 * @return the profile
	 */
	public Profile getProfile() {
		return profile;
	}

	/**
	 * Update.
	 *
	 * @param faculty_list the faculty list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public void update(List<Faculty> faculty_list) throws IOException {
		faculty_list.add(this);
		serialize_Facultylist(faculty_list);
	}

	/**
	 * Serialize facultylist.
	 *
	 * @param facultylist the facultylist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Facultylist(List<Faculty> facultylist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/FacultyList"));
			outFile.writeObject(facultylist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * The Class MyInfo.
	 */
	public static class MyInfo {

		/** The rname. */
		private SimpleStringProperty rname, purp, time, book;

		/** The checked. */
		private SimpleBooleanProperty checked;

		/**
		 * Instantiates a new my info.
		 *
		 * @param name the name
		 * @param p    the p
		 * @param t    the t
		 * @param b    the b
		 */
		MyInfo(String name, String p, String t, String b) {
			rname = new SimpleStringProperty(name);
			purp = new SimpleStringProperty(p);
			time = new SimpleStringProperty(t);
			book = new SimpleStringProperty(b);
			checked = new SimpleBooleanProperty(false);
		}

		/**
		 * Gets the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return rname.get();
		}

		/**
		 * Gets the purpose.
		 *
		 * @return the purpose
		 */
		public String getPurpose() {
			return purp.get();
		}

		/**
		 * Gets the time.
		 *
		 * @return the time
		 */
		public String getTime() {
			return time.get();
		}

		/**
		 * Gets the book.
		 *
		 * @return the book
		 */
		public String getBook() {
			return book.get();
		}

		/**
		 * Checks if is checked.
		 *
		 * @return true, if is checked
		 */
		public boolean isChecked() {
			return checked.get();
		}

		/**
		 * Checked property.
		 *
		 * @return the boolean property
		 */
		public BooleanProperty checkedProperty() {
			return checked;
		}

		/**
		 * Sets the checked.
		 *
		 * @param checked the new checked
		 */
		public void setChecked(boolean checked) {
			this.checked.set(checked);
		}
	}

	/**
	 * The Class MyCourse.
	 */
	public static class MyCourse {

		/** The name. */
		private SimpleStringProperty name, time, room;

		/**
		 * Instantiates a new my course.
		 *
		 * @param cname the cname
		 * @param p     the p
		 * @param t     the t
		 */
		MyCourse(String cname, String p, String t) {
			name = new SimpleStringProperty(cname);
			time = new SimpleStringProperty(p);
			room = new SimpleStringProperty(t);
		}

		/**
		 * Gets the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return name.get();
		}

		/**
		 * Gets the time.
		 *
		 * @return the time
		 */
		public String getTime() {
			return time.get();
		}

		/**
		 * Gets the room.
		 *
		 * @return the room
		 */
		public String getRoom() {
			return room.get();
		}
	}
}

/**
 * The Class Student.
 */
class Student extends User {
	private static final long serialVersionUID = -1277339274892162692L;

	/** The profile. */
	private Profile profile;

	/** The list. */
	private transient List<Room> list;

	/** The courses. */
	private transient List<Course> courses;

	/** The mycourses. */
	public List<Course> mycourses, my_courses;

	/** The loggedout. */
	private transient int loggedout;

	/**
	 * Instantiates a new student.
	 */
	public Student() {
		profile = new Profile();
		list = new ArrayList<Room>();
		courses = new ArrayList<Course>();
		try {
			courses = course1.deserialize();
		} catch (ClassNotFoundException | IOException e1) {
			e1.printStackTrace();
		}
		mycourses = new ArrayList<Course>();
		for (Course c : courses) {
			if (c.gettype().equals("Mandatory"))
				mycourses.add(c);
		}
	}

	/**
	 * Start.
	 *
	 * @param primaryStage the primary stage
	 * @param student_list the student list
	 * @throws Exception the exception
	 */
	@SuppressWarnings("unchecked")
	public void start(final Stage primaryStage, final List<Student> student_list) throws Exception {
		loggedout = -1;
		currentOwnerEmail = profile.getemail();
		currentOwnerRole = "Student";
		my_courses = new ArrayList<Course>();
		final Button prof = createSidebarButton("My Profile", "./Images/profile1.png");
		final Button book = createSidebarButton("Send Request", "./Images/book.png");
		final Button check = createSidebarButton("Room Availability", "./Images/check1.png");
		final Button myBookings = createSidebarButton("My Bookings", "./Images/book.png");
		final Button course = createSidebarButton("My Courses", "./Images/course.png");
		final Button search = createSidebarButton("Search Courses", "./Images/search.png");
		final Button events = createSidebarButton("Events", "./Images/event.png");
		final Button logout = createSidebarButton("Sign Out", "./Images/logout1.png");

		final DashboardShell shell = createDashboardShell(profile, "Student",
				new Button[] { prof, book, check, myBookings, course, search, events }, logout);
		final StackPane window = shell.contentPane;

		prof.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(prof, "My Profile",
						"Account details & past 1 month booking history for " + profile.getname());
				shell.setContent(createProfileWithHistory(getProfile(), true));
			}
		});

		book.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(book, "Send Booking Request", "Submit a classroom request for HOD approval");
				book_room(window, shell.root,
						"Student-" + getProfile().getname() + "(" + getProfile().getrollno() + ")");
			}
		});

		check.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(check, "Room Availability", "Check timetable and event conflicts");
				avail_room(window, shell.root);
			}
		});

		myBookings.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(myBookings, "My Bookings", "Today's bookings (accepted, pending, and cancelled)");
				shell.setContent(createBookingsHistoryNode(getProfile(), true, "Today's Bookings",
						"All room requests and bookings for today"));
			}
		});

		course.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(course, "My Courses", "Registered courses and weekly class schedule");
				final TableView<MyCourse> table = new TableView<MyCourse>();
				table.setEditable(false);
				styleTable(table);

				final List<MyCourse> data = new ArrayList<MyCourse>();
				if (mycourses == null)
					mycourses = new ArrayList<Course>();
				for (int i = 0; i < mycourses.size(); i++) {
					String time_slot = "", rooms = "";
					for (int j = 0; j < mycourses.get(i).getRoomList().size(); j++) {
						if (j > 0) {
							time_slot += "\n";
							rooms += "\n";
						}
						time_slot += formatDayLabel(mycourses.get(i).getRoomList().get(j).getDay()) + " · "
								+ mycourses.get(i).getRoomList().get(j).gettime();
						rooms += mycourses.get(i).getRoomList().get(j).getRoom();
					}
					data.add(new MyCourse(mycourses.get(i).getcourse(), time_slot, rooms));
				}

				TableColumn<MyCourse, String> nameCol = new TableColumn<MyCourse, String>("Course");
				nameCol.setMinWidth(220);
				nameCol.setCellValueFactory(new PropertyValueFactory<MyCourse, String>("name"));
				setWrappedColumn(nameCol);

				TableColumn<MyCourse, String> slotCol = new TableColumn<MyCourse, String>("Time Slots");
				slotCol.setMinWidth(260);
				slotCol.setCellValueFactory(new PropertyValueFactory<MyCourse, String>("time"));
				setWrappedColumn(slotCol);

				TableColumn<MyCourse, String> roomCol = new TableColumn<MyCourse, String>("Rooms");
				roomCol.setMinWidth(140);
				roomCol.setCellValueFactory(new PropertyValueFactory<MyCourse, String>("room"));
				setWrappedColumn(roomCol);

				table.getColumns().addAll(nameCol, slotCol, roomCol);
				table.setItems(FXCollections.observableArrayList(data));
				table.setPlaceholder(
						new Label("No registered courses yet. Use Search Courses to enroll in electives."));

				shell.setContent(createTableCard("Registered Courses", "Courses currently enrolled in your timetable",
						table, null));
			}
		});

		search.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(search, "Search Courses", "Browse by post-condition keywords and register electives");

				final TextField sc = new TextField();
				sc.setPromptText("Enter keywords (e.g., design, systems, algorithms)...");
				sc.getStyleClass().add("apple-input");
				sc.setPrefHeight(38);
				HBox.setHgrow(sc, Priority.ALWAYS);

				final Button s = new Button("Search");
				s.getStyleClass().add("apple-primary-btn");
				s.setPrefHeight(38);
				addButtonPressScale(s);
				try {
					ImageView searchIcon = new ImageView(new Image(new FileInputStream("./Images/search2.png")));
					searchIcon.setFitHeight(16);
					searchIcon.setFitWidth(16);
					s.setGraphic(searchIcon);
				} catch (FileNotFoundException ignored) {
				}

				HBox searchBar = new HBox(10, sc, s);
				searchBar.setAlignment(Pos.CENTER_LEFT);

				final TableView<Courses> table = new TableView<Courses>();
				table.setEditable(true);
				styleTable(table);
				table.setPlaceholder(new Label("Enter keywords above and click Search to view matching courses."));

				try {
					courses = course1.deserialize();
				} catch (ClassNotFoundException | IOException e1) {
					e1.printStackTrace();
				}

				final List<Courses> data = new ArrayList<Courses>();

				TableColumn<Courses, String> nameCol = new TableColumn<Courses, String>("Course");
				nameCol.setMinWidth(210);
				nameCol.setCellValueFactory(new PropertyValueFactory<Courses, String>("name"));
				setWrappedColumn(nameCol);

				TableColumn<Courses, String> slotCol = new TableColumn<Courses, String>("Time Slot");
				slotCol.setMinWidth(175);
				slotCol.setCellValueFactory(new PropertyValueFactory<Courses, String>("time"));
				setWrappedColumn(slotCol);

				TableColumn<Courses, String> roomCol = new TableColumn<Courses, String>("Room");
				roomCol.setMinWidth(85);
				roomCol.setCellValueFactory(new PropertyValueFactory<Courses, String>("room"));
				setWrappedColumn(roomCol);

				final TableColumn<Courses, List<String>> pcCol = new TableColumn<Courses, List<String>>(
						"Post Conditions");
				pcCol.setMinWidth(270);
				pcCol.setCellValueFactory(new PropertyValueFactory<Courses, List<String>>("pC"));
				pcCol.setCellFactory(
						new Callback<TableColumn<Courses, List<String>>, TableCell<Courses, List<String>>>() {
							@Override
							public TableCell<Courses, List<String>> call(TableColumn<Courses, List<String>> param) {
								return new TableCell<Courses, List<String>>() {
									private final javafx.scene.text.Text text = new javafx.scene.text.Text();
									{
										text.wrappingWidthProperty().bind(pcCol.widthProperty().subtract(18));
										text.getStyleClass().add("apple-table-text");
										setGraphic(text);
									}

									@Override
									protected void updateItem(List<String> items, boolean empty) {
										super.updateItem(items, empty);
										if (empty || items == null || items.isEmpty()) {
											text.setText(null);
											setGraphic(null);
										} else {
											StringBuilder sb = new StringBuilder();
											for (int idx = 0; idx < items.size(); idx++) {
												String pcItem = items.get(idx);
												if (pcItem != null && !pcItem.trim().isEmpty()) {
													if (sb.length() > 0) {
														sb.append(" • ");
													}
													sb.append(pcItem.trim());
												}
											}
											text.setText(sb.toString());
											setGraphic(text);
										}
									}
								};
							}
						});

				TableColumn<Courses, Boolean> c2 = new TableColumn<Courses, Boolean>("Register");
				c2.setCellValueFactory(new PropertyValueFactory<Courses, Boolean>("checked"));
				c2.setCellFactory(CheckBoxTableCell.forTableColumn(new Callback<Integer, ObservableValue<Boolean>>() {
					@Override
					public ObservableValue<Boolean> call(Integer param) {
						if (data.get(param).getName().contains("Mandatory"))
							data.get(param).setChecked(false);
						return data.get(param).checkedProperty();
					}
				}));
				c2.setEditable(true);
				c2.setMinWidth(90);

				table.getColumns().addAll(nameCol, slotCol, roomCol, pcCol, c2);

				final Label statusBanner = new Label();
				statusBanner.setManaged(false);
				statusBanner.setVisible(false);

				final Button register = new Button("Register Selected");
				register.getStyleClass().add("apple-success-btn");
				addButtonPressScale(register);

				sc.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent ev) {
						s.fire();
					}
				});

				s.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent e1) {
						data.clear();
						table.setItems(FXCollections.observableArrayList(data));
						String kw = sc.getText() == null ? "" : sc.getText().trim();
						if (courses != null) {
							for (int i = 0; i < courses.size(); i++) {
								int var = -1;
								String time_slot = "";
								String rooms = "";
								for (int j = 0; j < courses.get(i).getPc().size(); j++) {
									if (courses.get(i).getPc().get(j).replace(".", "").toLowerCase()
											.contains(kw.toLowerCase())) {
										var = i;
										break;
									}
								}
								if (var != -1) {
									for (int k = 0; k < courses.get(var).getRoomList().size(); k++) {
										if (k > 0) {
											time_slot += "\n";
											rooms += "\n";
										}
										time_slot += formatDayLabel(courses.get(var).getRoomList().get(k).getDay())
												+ " · " + courses.get(var).getRoomList().get(k).gettime();
										rooms += courses.get(var).getRoomList().get(k).getRoom();
									}
									data.add(new Courses(
											courses.get(var).getcourse() + " (" + courses.get(var).gettype() + ")",
											time_slot, rooms, courses.get(var).getPc()));
								}
							}
						}
						table.setItems(FXCollections.observableArrayList(data));
						if (data.isEmpty()) {
							mainPage.setStatusBanner(statusBanner, "No courses matched \"" + kw + "\".", "info");
						} else {
							mainPage.setStatusBanner(statusBanner, "Showing " + data.size()
									+ " matching course(s). Mandatory courses cannot be toggled.", "info");
						}
					}
				});

				register.setOnAction(new EventHandler<ActionEvent>() {
					@Override
					public void handle(ActionEvent e1) {
						if (mycourses == null)
							mycourses = new ArrayList<Course>();
						List<Course> selectedCourses = new ArrayList<Course>();
						for (int i = 0; i < data.size(); i++) {
							if (data.get(i).isChecked() && data.get(i).getName().contains("Elective")) {
								String selectedName = data.get(i).getName().replace("(HSS Elective)", "")
										.replace("(Elective)", "").trim();
								for (Course c : courses) {
									if (c.getcourse().trim().equalsIgnoreCase(selectedName)) {
										selectedCourses.add(c);
										break;
									}
								}
							}
						}
						if (selectedCourses.isEmpty()) {
							mainPage.setStatusBanner(statusBanner, "Select an elective course to register.", "error");
							return;
						}
						boolean anyRegistered = false;
						boolean anyAlreadyReg = false;
						boolean anyConflict = false;
						for (Course cand : selectedCourses) {
							boolean alreadyReg = false;
							boolean conflict = false;
							for (Course existing : mycourses) {
								if (cand.getcourse().trim().equalsIgnoreCase(existing.getcourse().trim())) {
									alreadyReg = true;
									break;
								}
								if (coursesConflict(cand, existing)) {
									conflict = true;
									break;
								}
							}
							if (!alreadyReg && !conflict) {
								for (Course other : selectedCourses) {
									if (other != cand && coursesConflict(cand, other)) {
										conflict = true;
										break;
									}
								}
							}
							if (alreadyReg) {
								anyAlreadyReg = true;
							} else if (conflict) {
								anyConflict = true;
							} else {
								mycourses.add(cand);
								my_courses = mycourses;
								anyRegistered = true;
							}
						}
						if (anyRegistered) {
							for (int sIdx = 0; sIdx < student_list.size(); sIdx++) {
								if (student_list.get(sIdx).getProfile().getemail()
										.equalsIgnoreCase(getProfile().getemail())) {
									student_list.set(sIdx, Student.this);
									break;
								}
							}
							try {
								serialize_Studentlist(student_list);
							} catch (IOException ex) {
								ex.printStackTrace();
							}
							mainPage.setStatusBanner(statusBanner, "Course registration updated successfully.",
									"success");
						} else if (anyConflict) {
							mainPage.setStatusBanner(statusBanner, "Timings in conflict with your current timetable.",
									"error");
						} else if (anyAlreadyReg) {
							mainPage.setStatusBanner(statusBanner, "Selected course is already registered.", "error");
						}
					}
				});

				FlowPane actionRow = new FlowPane(12, 10);
				actionRow.setAlignment(Pos.CENTER_LEFT);
				register.setMinWidth(Region.USE_PREF_SIZE);
				statusBanner.setWrapText(true);
				actionRow.getChildren().addAll(register, statusBanner);
				VBox card = createTableCard("Course Directory", "Search courses and register for available electives",
						table, actionRow);
				card.getChildren().add(1, searchBar);
				shell.setContent(card);
			}
		});

		events.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(events, "Events", "Approved special events and room reservations");
				final TableView<MyInfo> table = new TableView<MyInfo>();
				table.setEditable(false);
				styleTable(table);

				try {
					list = deserialize_RoomBookedList();
				} catch (ClassNotFoundException | IOException e1) {
					e1.printStackTrace();
				}

				final List<MyInfo> data = new ArrayList<MyInfo>();
				for (int i = 0; i < list.size(); i++) {
					if (list.get(i).getdate() != null) {
						data.add(new MyInfo(
								list.get(i).getRoom(), list.get(i).getcourse(), formatDayLabel(list.get(i).getDay())
										+ " · " + list.get(i).getdate() + " · " + list.get(i).gettime(),
								list.get(i).getUser()));
					}
				}

				TableColumn<MyInfo, String> roomCol = new TableColumn<MyInfo, String>("Room");
				roomCol.setMinWidth(100);
				roomCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("name"));
				setWrappedColumn(roomCol);

				TableColumn<MyInfo, String> purpCol = new TableColumn<MyInfo, String>("Purpose");
				purpCol.setMinWidth(220);
				purpCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("purpose"));
				setWrappedColumn(purpCol);

				TableColumn<MyInfo, String> timeCol = new TableColumn<MyInfo, String>("Schedule");
				timeCol.setMinWidth(210);
				timeCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("time"));
				setWrappedColumn(timeCol);

				TableColumn<MyInfo, String> bookCol = new TableColumn<MyInfo, String>("Booked By");
				bookCol.setMinWidth(170);
				bookCol.setCellValueFactory(new PropertyValueFactory<MyInfo, String>("book"));
				setWrappedColumn(bookCol);

				table.getColumns().addAll(roomCol, purpCol, timeCol, bookCol);
				table.setItems(FXCollections.observableArrayList(data));
				table.setPlaceholder(new Label("No upcoming campus events found."));

				shell.setContent(
						createTableCard("Upcoming Events", "Special room bookings across campus", table, null));
			}
		});

		logout.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				shell.setActive(logout, "Sign Out", "Confirm session exit");
				logout(primaryStage, window, shell.root, new Runnable() {
					@Override
					public void run() {
						prof.fire();
					}
				});
				loggedout = 0;
				if (loggedout == 0) {
					for (Student stu : student_list) {
						if (stu.getProfile().getemail().equalsIgnoreCase(getProfile().getemail())
								&& stu.getProfile().getpassword().equals(getProfile().getpassword())) {
							student_list.remove(stu);
							break;
						}
					}
					try {
						update(student_list);
					} catch (IOException e1) {
						e1.printStackTrace();
					}
				}
			}
		});

		setAppleScene(primaryStage, shell.root, "Classroom Booking Portal | Student | " + profile.getname());
		prof.fire();
	}

	/**
	 * Sets the profile.
	 *
	 * @param name     the name
	 * @param email    the email
	 * @param password the password
	 * @param usertype the usertype
	 * @param prog     the prog
	 * @param branch   the branch
	 * @param roll     the roll
	 */
	public void set_Profile(String name, String email, String password, String usertype, String prog, String branch,
			String roll) {
		profile.setname(name);
		profile.setemail(email);
		profile.setpassword(password);
		profile.setusertype(usertype);
		profile.setprogram(prog);
		profile.setbranch(branch);
		profile.setrollno(roll);
	}

	/**
	 * Gets the profile.
	 *
	 * @return the profile
	 */
	public Profile getProfile() {
		return profile;
	}

	static boolean coursesConflict(Course a, Course b) {
		if (a.getRoomList() == null || b.getRoomList() == null)
			return false;
		for (Room r1 : a.getRoomList()) {
			if (r1.gettime() == null)
				continue;
			String[] p1 = r1.gettime().split("-");
			if (p1.length != 2)
				continue;
			int s1 = parseCourseHHMM(p1[0]), e1 = parseCourseHHMM(p1[1]);
			if (s1 < 0 || e1 < 0)
				continue;
			for (Room r2 : b.getRoomList()) {
				if (r1.getDay() != r2.getDay() || r2.gettime() == null)
					continue;
				String[] p2 = r2.gettime().split("-");
				if (p2.length != 2)
					continue;
				int s2 = parseCourseHHMM(p2[0]), e2 = parseCourseHHMM(p2[1]);
				if (s2 < 0 || e2 < 0)
					continue;
				if (s1 < e2 && e1 > s2)
					return true;
			}
		}
		return false;
	}

	private static int parseCourseHHMM(String s) {
		if (s == null || !s.trim().matches("\\d{3,4}"))
			return -1;
		int v = Integer.parseInt(s.trim());
		return (v / 100) * 60 + (v % 100);
	}

	/**
	 * Update.
	 *
	 * @param student_list the student list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public void update(List<Student> student_list) throws IOException {
		if (mycourses == null)
			mycourses = new ArrayList<Course>();
		student_list.add(this);
		serialize_Studentlist(student_list);
	}

	/**
	 * The Class MyInfo.
	 */
	public static class MyInfo {

		/** The rname. */
		private SimpleStringProperty rname, purp, time, book;

		/**
		 * Instantiates a new my info.
		 *
		 * @param name the name
		 * @param p    the p
		 * @param t    the t
		 * @param b    the b
		 */
		MyInfo(String name, String p, String t, String b) {
			rname = new SimpleStringProperty(name);
			purp = new SimpleStringProperty(p);
			time = new SimpleStringProperty(t);
			book = new SimpleStringProperty(b);
		}

		/**
		 * Gets the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return rname.get();
		}

		/**
		 * Gets the purpose.
		 *
		 * @return the purpose
		 */
		public String getPurpose() {
			return purp.get();
		}

		/**
		 * Gets the time.
		 *
		 * @return the time
		 */
		public String getTime() {
			return time.get();
		}

		/**
		 * Gets the book.
		 *
		 * @return the book
		 */
		public String getBook() {
			return book.get();
		}
	}

	/**
	 * The Class Courses.
	 */
	public static class Courses {

		/** The rname. */
		private SimpleStringProperty rname, time, room;

		/** The post. */
		private List<String> post;

		/** The checked. */
		private SimpleBooleanProperty checked;

		/**
		 * Instantiates a new courses.
		 *
		 * @param name the name
		 * @param t    the t
		 * @param r    the r
		 * @param list the list
		 */
		Courses(String name, String t, String r, List<String> list) {
			rname = new SimpleStringProperty(name);
			time = new SimpleStringProperty(t);
			room = new SimpleStringProperty(r);
			post = list;
			checked = new SimpleBooleanProperty(false);
		}

		/**
		 * Gets the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return rname.get();
		}

		/**
		 * Gets the time.
		 *
		 * @return the time
		 */
		public String getTime() {
			return time.get();
		}

		/**
		 * Gets the room.
		 *
		 * @return the room
		 */
		public String getRoom() {
			return room.get();
		}

		/**
		 * Gets the pc.
		 *
		 * @return the pc
		 */
		public List<String> getPC() {
			return post;
		}

		/**
		 * Checks if is checked.
		 *
		 * @return true, if is checked
		 */
		public boolean isChecked() {
			return checked.get();
		}

		/**
		 * Checked property.
		 *
		 * @return the boolean property
		 */
		public BooleanProperty checkedProperty() {
			return checked;
		}

		/**
		 * Sets the checked.
		 *
		 * @param checked the new checked
		 */
		public void setChecked(boolean checked) {
			this.checked.set(checked);
		}
	}

	/**
	 * The Class MyCourse.
	 */
	public static class MyCourse {

		/** The name. */
		private SimpleStringProperty name, time, room;

		/**
		 * Instantiates a new my course.
		 *
		 * @param cname the cname
		 * @param p     the p
		 * @param t     the t
		 */
		MyCourse(String cname, String p, String t) {
			name = new SimpleStringProperty(cname);
			time = new SimpleStringProperty(p);
			room = new SimpleStringProperty(t);
		}

		/**
		 * Gets the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return name.get();
		}

		/**
		 * Gets the time.
		 *
		 * @return the time
		 */
		public String getTime() {
			return time.get();
		}

		/**
		 * Gets the room.
		 *
		 * @return the room
		 */
		public String getRoom() {
			return room.get();
		}
	}

	/**
	 * Deserialize.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Course> deserialize() throws IOException, ClassNotFoundException {
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/Monsoon2017_Course_info"));
			List<Course> list = new ArrayList<Course>();
			list = (List<Course>) inFile.readObject();
			return list;
		} finally {
			inFile.close();
		}
	}

	/**
	 * Serialize studentlist.
	 *
	 * @param studentlist the studentlist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Studentlist(List<Student> studentlist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/StudentList"));
			outFile.writeObject(studentlist);
		} finally {
			outFile.close();
		}
	}
}

/**
 * The Class mainPage.
 */
class mainPage {
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
	private static boolean darkThemeEnabled = false;
	protected static final double APP_WIDTH = 1220;
	protected static final double APP_HEIGHT = 760;

	protected static boolean isDarkThemeEnabled() {
		return darkThemeEnabled;
	}

	protected static void setDarkThemeEnabled(boolean enabled) {
		darkThemeEnabled = enabled;
	}

	protected static void syncThemeClass(javafx.scene.Parent rootNode) {
		if (rootNode == null) {
			return;
		}
		if (darkThemeEnabled) {
			if (!rootNode.getStyleClass().contains("apple-dark")) {
				rootNode.getStyleClass().add("apple-dark");
			}
		} else {
			rootNode.getStyleClass().remove("apple-dark");
		}
	}

	protected static boolean isValidEmail(String email) {
		return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
	}

	protected static void applyAppleTheme(Scene scene) {
		File css = new File("./src/apple-ui.css");
		if (css.exists()) {
			String uri = css.toURI().toString();
			if (!scene.getStylesheets().contains(uri)) {
				scene.getStylesheets().add(uri);
			}
		}
		if (scene != null && scene.getRoot() != null) {
			syncThemeClass(scene.getRoot());
		}
	}

	protected static void animateEntrance(Node node) {
		node.setOpacity(0);
		node.setTranslateY(12);
		FadeTransition fade = new FadeTransition(Duration.millis(220), node);
		fade.setFromValue(0);
		fade.setToValue(1);
		fade.setInterpolator(Interpolator.EASE_OUT);

		TranslateTransition slide = new TranslateTransition(Duration.millis(240), node);
		slide.setFromY(12);
		slide.setToY(0);
		slide.setInterpolator(Interpolator.EASE_OUT);

		new ParallelTransition(fade, slide).play();
	}

	protected static void addButtonPressScale(final Button btn) {
		btn.setOnMousePressed(new EventHandler<MouseEvent>() {
			@Override
			public void handle(MouseEvent e) {
				ScaleTransition st = new ScaleTransition(Duration.millis(80), btn);
				st.setToX(0.97);
				st.setToY(0.97);
				st.play();
			}
		});
		btn.setOnMouseReleased(new EventHandler<MouseEvent>() {
			@Override
			public void handle(MouseEvent e) {
				ScaleTransition st = new ScaleTransition(Duration.millis(100), btn);
				st.setToX(1.0);
				st.setToY(1.0);
				st.play();
			}
		});
	}

	protected static void setStatusBanner(Label banner, String text, String statusType) {
		if (text == null || text.trim().isEmpty()) {
			banner.setVisible(false);
			return;
		}
		banner.getStyleClass().removeAll("status-pill-info", "status-pill-success", "status-pill-error");
		if ("success".equals(statusType)) {
			banner.getStyleClass().add("status-pill-success");
		} else if ("error".equals(statusType)) {
			banner.getStyleClass().add("status-pill-error");
		} else {
			banner.getStyleClass().add("status-pill-info");
		}
		banner.setText(text);
		banner.setVisible(true);
		FadeTransition fade = new FadeTransition(Duration.millis(180), banner);
		fade.setFromValue(0.35);
		fade.setToValue(1.0);
		fade.play();
	}

	protected static StackPane buildHeroBackdrop(String imagePath) {
		StackPane root = new StackPane();
		root.setStyle("-fx-background-color: #F4F6FA;");
		File imgFile = new File(imagePath);
		if (imgFile.exists()) {
			try {
				ImageView bg = new ImageView(new Image(new FileInputStream(imgFile)));
				bg.setPreserveRatio(false);
				bg.fitWidthProperty().bind(root.widthProperty());
				bg.fitHeightProperty().bind(root.heightProperty());
				bg.setOpacity(1.0);
				root.getChildren().add(bg);
			} catch (FileNotFoundException ignored) {
			}
		}
		return root;
	}

	protected static void setAppleScene(Stage stage, javafx.scene.Parent root, String title) {
		Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
		double defaultW = Math.min(APP_WIDTH, Math.max(360, bounds.getWidth() * 0.92));
		double defaultH = Math.min(APP_HEIGHT, Math.max(560, bounds.getHeight() * 0.90));
		double w = stage.getScene() != null && stage.getScene().getWidth() > 0 ? stage.getScene().getWidth() : defaultW;
		double h = stage.getScene() != null && stage.getScene().getHeight() > 0 ? stage.getScene().getHeight()
				: defaultH;
		Scene scene = new Scene(root, w, h);
		applyAppleTheme(scene);
		stage.setTitle(title);
		stage.setMinWidth(360);
		stage.setMinHeight(560);
		stage.setScene(scene);
		stage.show();
	}

	protected static ScrollPane wrapResponsiveCard(final Region card) {
		final StackPane holder = new StackPane(card);
		holder.setAlignment(Pos.CENTER);
		holder.setPadding(new Insets(24));
		holder.setStyle("-fx-background-color: transparent;");
		ScrollPane scroll = new ScrollPane(holder);
		scroll.setFitToWidth(true);
		scroll.setFitToHeight(true);
		scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
		scroll.getStyleClass().add("apple-scroll");
		holder.widthProperty().addListener(new ChangeListener<Number>() {
			@Override
			public void changed(ObservableValue<? extends Number> obs, Number oldW, Number newW) {
				holder.setPadding(newW.doubleValue() < 520 ? new Insets(14) : new Insets(28));
			}
		});
		return scroll;
	}

	protected static void showIconValidator(ContextMenu validator, javafx.scene.Node anchor, String imagePath,
			String message, String textColor, Side side, double dx, double dy) {
		try {
			ImageView imageView = new ImageView(new Image(new FileInputStream(imagePath)));
			imageView.setFitHeight(message.isEmpty() ? 17 : 15);
			imageView.setFitWidth(20);
			validator.getItems().clear();
			MenuItem item = new MenuItem(message, imageView);
			if (!message.isEmpty() && textColor != null) {
				item.setStyle("-fx-text-fill: " + textColor + ";");
			}
			validator.getItems().add(item);
			validator.show(anchor, side, dx, dy);
		} catch (FileNotFoundException e1) {
			e1.printStackTrace();
		}
	}

	/**
	 * Main page.
	 *
	 * @param primaryStage the primary stage
	 * @throws FileNotFoundException the file not found exception
	 */
	public void MainPage(final Stage primaryStage) throws FileNotFoundException {
		StackPane backdrop = buildHeroBackdrop("./Images/BCET.png");

		final VBox card = new VBox(18);
		card.setAlignment(Pos.CENTER_LEFT);
		card.setPadding(new Insets(36, 40, 36, 40));
		card.setMaxWidth(540);
		card.setMaxHeight(Region.USE_PREF_SIZE);
		card.getStyleClass().add("apple-glass-card");

		Label badge = new Label("CAMPUS SPACE PORTAL");
		badge.getStyleClass().add("apple-badge");

		Label title = new Label("Classroom Booking\nPortal");
		title.getStyleClass().add("apple-title-xl");
		title.setWrapText(true);

		Label subtitle = new Label(
				"Reserve lecture halls, check live room availability, review student requests, and manage your courses in one clean workspace.");
		subtitle.getStyleClass().add("apple-subtitle");
		subtitle.setWrapText(true);
		subtitle.setLineSpacing(3);

		final Button login = new Button("Sign In");
		login.getStyleClass().add("apple-primary-btn");
		login.setPrefWidth(180);
		login.setPrefHeight(44);
		addButtonPressScale(login);

		final Button signup = new Button("Create Account");
		signup.getStyleClass().add("apple-secondary-btn");
		signup.setPrefWidth(180);
		signup.setPrefHeight(44);
		addButtonPressScale(signup);

		FlowPane actions = new FlowPane(12, 12);
		actions.setAlignment(Pos.CENTER_LEFT);
		actions.setPadding(new Insets(8, 0, 0, 0));
		actions.getChildren().addAll(login, signup);

		Label footerNote = new Label("Supports any valid email address across HOD, Faculty, and Student accounts.");
		footerNote.setStyle("-fx-text-fill: #8E8E93; -fx-font-size: 12px;");
		footerNote.setWrapText(true);

		card.getChildren().addAll(badge, title, subtitle, actions, footerNote);
		card.widthProperty().addListener(new ChangeListener<Number>() {
			@Override
			public void changed(ObservableValue<? extends Number> obs, Number oldW, Number newW) {
				card.setPadding(newW.doubleValue() < 420 ? new Insets(24, 22, 24, 22) : new Insets(36, 40, 36, 40));
			}
		});
		backdrop.getChildren().add(wrapResponsiveCard(card));

		login.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				try {
					new Login().login(primaryStage);
				} catch (FileNotFoundException e1) {
					e1.printStackTrace();
				}
			}
		});

		signup.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				try {
					new Signup().signup(primaryStage);
				} catch (FileNotFoundException e1) {
					e1.printStackTrace();
				}
			}
		});

		setAppleScene(primaryStage, backdrop, "Classroom Booking Portal");
		animateEntrance(card);
	}
}

/**
 * The Class Login.
 */
class Login extends mainPage implements Serializable {
	private static final long serialVersionUID = -8584144750497774291L;

	/** The email id. */
	String email_id, password;

	/** The user. */
	User user;

	/**
	 * Login.
	 *
	 * @param primaryStage the primary stage
	 * @throws FileNotFoundException the file not found exception
	 */
	public void login(Stage primaryStage) throws FileNotFoundException {
		start(primaryStage);
	}

	/**
	 * Start.
	 *
	 * @param primaryStage the primary stage
	 * @throws FileNotFoundException the file not found exception
	 */
	public void start(final Stage primaryStage) throws FileNotFoundException {
		StackPane backdrop = buildHeroBackdrop("./Images/BCET.png");

		VBox card = new VBox(16);
		card.setAlignment(Pos.CENTER_LEFT);
		card.setPadding(new Insets(34, 38, 34, 38));
		card.setMaxWidth(440);
		card.setMaxHeight(Region.USE_PREF_SIZE);
		card.getStyleClass().add("apple-glass-card");

		Button back = new Button("\u2190  Back");
		back.getStyleClass().add("apple-ghost-btn");
		back.setPadding(new Insets(4, 10, 4, 0));

		HBox headerRow = new HBox(12);
		headerRow.setAlignment(Pos.CENTER_LEFT);
		Label avatarBadge = new Label("CB");
		avatarBadge.getStyleClass().add("apple-avatar");
		avatarBadge.setMinSize(44, 44);
		avatarBadge.setPrefSize(44, 44);
		avatarBadge.setAlignment(Pos.CENTER);

		VBox titleBox = new VBox(2);
		Label heading = new Label("Sign In");
		heading.getStyleClass().add("apple-title-lg");
		Label sub = new Label("Use your email and password to continue");
		sub.getStyleClass().add("apple-subtitle");
		titleBox.getChildren().addAll(heading, sub);
		headerRow.getChildren().addAll(avatarBadge, titleBox);

		Label emailLbl = new Label("Email ID");
		emailLbl.getStyleClass().add("apple-field-label");
		final TextField uField = new TextField();
		uField.setPromptText("name@example.com");
		uField.getStyleClass().add("apple-input");
		uField.setPrefHeight(42);
		VBox emailGroup = new VBox(6, emailLbl, uField);

		Label passLbl = new Label("Password");
		passLbl.getStyleClass().add("apple-field-label");
		final PasswordField passField = new PasswordField();
		passField.setPromptText("Enter your password");
		passField.getStyleClass().add("apple-input");
		passField.setPrefHeight(42);
		VBox passGroup = new VBox(6, passLbl, passField);

		final Label statusBanner = new Label();
		statusBanner.setWrapText(true);
		statusBanner.setMaxWidth(Double.MAX_VALUE);
		statusBanner.setVisible(false);
		statusBanner.managedProperty().bind(statusBanner.visibleProperty());

		final Button login = new Button("Sign In");
		login.getStyleClass().add("apple-primary-btn");
		login.setMaxWidth(Double.MAX_VALUE);
		login.setPrefHeight(44);
		login.setDefaultButton(true);
		addButtonPressScale(login);

		login.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				email_id = uField.getText() == null ? "" : uField.getText().trim();
				password = passField.getText() == null ? "" : passField.getText();

				if (email_id.isEmpty()) {
					setStatusBanner(statusBanner, "Please enter your email address.", "error");
					uField.requestFocus();
					return;
				}
				if (!isValidEmail(email_id)) {
					setStatusBanner(statusBanner, "Please enter a valid email address.", "error");
					uField.requestFocus();
					return;
				}
				if (password.isEmpty()) {
					setStatusBanner(statusBanner, "Please enter your password.", "error");
					passField.requestFocus();
					return;
				}

				try {
					user = getUser(email_id, password);
					if (user == null) {
						passField.clear();
						setStatusBanner(statusBanner, "Invalid email ID or password.", "error");
						passField.requestFocus();
						return;
					}
					if (user instanceof Admin) {
						Admin admin = (Admin) user;
						admin.start(primaryStage, get_AdminList());
					} else if (user instanceof Faculty) {
						Faculty faculty = (Faculty) user;
						faculty.start(primaryStage, get_FacultyList());
					} else {
						Student student = (Student) user;
						student.start(primaryStage, get_StudentList());
					}
				} catch (Exception e1) {
					e1.printStackTrace();
					setStatusBanner(statusBanner, "Unable to sign in. Please try again.", "error");
				}
			}
		});

		uField.focusedProperty().addListener(new ChangeListener<Boolean>() {
			@Override
			public void changed(ObservableValue<? extends Boolean> arg0, Boolean oldVal, Boolean newVal) {
				if (newVal)
					statusBanner.setVisible(false);
			}
		});
		passField.focusedProperty().addListener(new ChangeListener<Boolean>() {
			@Override
			public void changed(ObservableValue<? extends Boolean> arg0, Boolean oldVal, Boolean newVal) {
				if (newVal)
					statusBanner.setVisible(false);
			}
		});

		back.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				try {
					MainPage(primaryStage);
				} catch (FileNotFoundException e1) {
					e1.printStackTrace();
				}
			}
		});

		card.getChildren().addAll(back, headerRow, emailGroup, passGroup, statusBanner, login);
		backdrop.getChildren().add(wrapResponsiveCard(card));

		setAppleScene(primaryStage, backdrop, "Classroom Booking Portal | Sign In");
		animateEntrance(card);
	}

	/**
	 * Gets the user.
	 *
	 * @param email    the email
	 * @param password the password
	 * @return the user
	 * @throws ClassNotFoundException the class not found exception
	 * @throws IOException            Signals that an I/O exception has occurred.
	 */
	private User getUser(String email, String password) throws ClassNotFoundException, IOException {
		Admin ad = A_deserialize(email, password);
		if (ad != null)
			return ad;
		Faculty fac = F_deserialize(email, password);
		if (fac != null)
			return fac;
		return S_deserialize(email, password);
	}

	/**
	 * A deserialize.
	 *
	 * @param email    the email
	 * @param password the password
	 * @return the admin
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static Admin A_deserialize(String email, String password) throws IOException, ClassNotFoundException {
		File f = new File("./src/AdminList");
		if (!f.exists())
			return null;
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream(f));
			List<Admin> list = (List<Admin>) inFile.readObject();
			for (Admin admin : list) {
				if (admin.getProfile().getemail().equalsIgnoreCase(email)
						&& admin.getProfile().getpassword().equals(password))
					return admin;
			}
		} finally {
			if (inFile != null)
				inFile.close();
		}
		return null;
	}

	/**
	 * F deserialize.
	 *
	 * @param email    the email
	 * @param password the password
	 * @return the faculty
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static Faculty F_deserialize(String email, String password) throws IOException, ClassNotFoundException {
		File f = new File("./src/FacultyList");
		if (!f.exists())
			return null;
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream(f));
			List<Faculty> list = (List<Faculty>) inFile.readObject();
			for (Faculty faculty : list) {
				if (faculty.getProfile().getemail().equalsIgnoreCase(email)
						&& faculty.getProfile().getpassword().equals(password))
					return faculty;
			}
		} finally {
			if (inFile != null)
				inFile.close();
		}
		return null;
	}

	/**
	 * S deserialize.
	 *
	 * @param email    the email
	 * @param password the password
	 * @return the student
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static Student S_deserialize(String email, String password) throws IOException, ClassNotFoundException {
		File f = new File("./src/StudentList");
		if (!f.exists())
			return null;
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream(f));
			List<Student> list = (List<Student>) inFile.readObject();
			for (Student student : list) {
				if (student.getProfile().getemail().equalsIgnoreCase(email)
						&& student.getProfile().getpassword().equals(password))
					return student;
			}
		} finally {
			if (inFile != null)
				inFile.close();
		}
		return null;
	}

	/**
	 * Serialize adminlist.
	 *
	 * @param adminlist the adminlist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Adminlist(List<Admin> adminlist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/AdminList"));
			outFile.writeObject(adminlist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize facultylist.
	 *
	 * @param facultylist the facultylist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Facultylist(List<Faculty> facultylist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/FacultyList"));
			outFile.writeObject(facultylist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize studentlist.
	 *
	 * @param studentlist the studentlist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Studentlist(List<Student> studentlist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/StudentList"));
			outFile.writeObject(studentlist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Gets the admin list.
	 *
	 * @return the admin list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Admin> get_AdminList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/AdminList"));
			List<Admin> list = new ArrayList<Admin>();
			list = (List<Admin>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Gets the faculty list.
	 *
	 * @return the faculty list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Faculty> get_FacultyList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/FacultyList"));
			List<Faculty> list = new ArrayList<Faculty>();
			list = (List<Faculty>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Gets the student list.
	 *
	 * @return the student list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Student> get_StudentList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/StudentList"));
			List<Student> list = new ArrayList<Student>();
			list = (List<Student>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}
}

/**
 * The Class Signup.
 */
class Signup extends mainPage implements Serializable {
	private static final long serialVersionUID = 5460233406825404733L;

	/** The name. */
	private String name, roll_no, id_no, email_id, password, password1, user_type, prog, branch_name;

	/** The admin. */
	private Admin admin;

	/** The faculty. */
	private Faculty faculty;

	/** The student. */
	private Student student;

	/**
	 * Signup.
	 *
	 * @param primaryStage the primary stage
	 * @throws FileNotFoundException the file not found exception
	 */
	public void signup(Stage primaryStage) throws FileNotFoundException {
		start(primaryStage);
	}

	/**
	 * Start.
	 *
	 * @param primaryStage the primary stage
	 * @throws FileNotFoundException the file not found exception
	 */
	public void start(final Stage primaryStage) throws FileNotFoundException {
		StackPane backdrop = buildHeroBackdrop("./Images/img.jpg");

		final VBox card = new VBox(14);
		card.setAlignment(Pos.CENTER_LEFT);
		card.setPadding(new Insets(26, 32, 26, 32));
		card.setMaxWidth(560);
		card.setMaxHeight(Region.USE_PREF_SIZE);
		card.getStyleClass().add("apple-glass-card");

		Button back = new Button("\u2190  Back");
		back.getStyleClass().add("apple-ghost-btn");
		back.setPadding(new Insets(2, 10, 2, 0));

		VBox titleBox = new VBox(2);
		Label heading = new Label("Create Account");
		heading.getStyleClass().add("apple-title-lg");
		Label sub = new Label("Register with any valid email address");
		sub.getStyleClass().add("apple-subtitle");
		titleBox.getChildren().addAll(heading, sub);

		final GridPane grid = new GridPane();
		grid.setHgap(16);
		grid.setVgap(12);

		Label uName = new Label("Full Name");
		uName.getStyleClass().add("apple-field-label");
		final TextField uField = new TextField();
		uField.setPromptText("John Doe");
		uField.getStyleClass().add("apple-input");
		uField.setPrefHeight(40);
		final VBox nameBox = new VBox(5, uName, uField);

		Label emailLbl = new Label("Email ID");
		emailLbl.getStyleClass().add("apple-field-label");
		final TextField eField = new TextField();
		eField.setPromptText("name@example.com");
		eField.getStyleClass().add("apple-input");
		eField.setPrefHeight(40);
		final VBox emailBox = new VBox(5, emailLbl, eField);

		Label passLbl = new Label("Password");
		passLbl.getStyleClass().add("apple-field-label");
		final PasswordField passField = new PasswordField();
		passField.setPromptText("Password");
		passField.getStyleClass().add("apple-input");
		passField.setPrefHeight(40);
		final VBox passBox = new VBox(5, passLbl, passField);

		Label cpassLbl = new Label("Confirm Password");
		cpassLbl.getStyleClass().add("apple-field-label");
		final PasswordField cpassField = new PasswordField();
		cpassField.setPromptText("Confirm Password");
		cpassField.getStyleClass().add("apple-input");
		cpassField.setPrefHeight(40);
		final VBox cpassBox = new VBox(5, cpassLbl, cpassField);

		Label typeLbl = new Label("Account Type");
		typeLbl.getStyleClass().add("apple-field-label");
		final ComboBox<String> myComboBox = new ComboBox<String>();
		myComboBox.setEditable(false);
		myComboBox.setPromptText("Select Role");
		myComboBox.setMaxWidth(Double.MAX_VALUE);
		myComboBox.setPrefHeight(40);
		myComboBox.getStyleClass().add("apple-combo");
		TypeUser(myComboBox);
		final VBox typeBox = new VBox(5, typeLbl, myComboBox);

		Label progLbl = new Label("Course / Program");
		progLbl.getStyleClass().add("apple-field-label");
		final ComboBox<String> myComboBox1 = new ComboBox<String>();
		myComboBox1.setEditable(false);
		myComboBox1.setPromptText("Select Course / Program");
		myComboBox1.setMaxWidth(Double.MAX_VALUE);
		myComboBox1.setPrefHeight(40);
		myComboBox1.getStyleClass().add("apple-combo");
		Program(myComboBox1);
		final VBox progBox = new VBox(5, progLbl, myComboBox1);
		progBox.setVisible(false);
		progBox.managedProperty().bind(progBox.visibleProperty());

		Label branchLbl = new Label("Branch");
		branchLbl.getStyleClass().add("apple-field-label");
		final ComboBox<String> myComboBox2 = new ComboBox<String>();
		myComboBox2.setEditable(false);
		myComboBox2.setPromptText("Select Branch");
		myComboBox2.setMaxWidth(Double.MAX_VALUE);
		myComboBox2.setPrefHeight(40);
		myComboBox2.getStyleClass().add("apple-combo");
		Branch(myComboBox2);
		final VBox branchBox = new VBox(5, branchLbl, myComboBox2);
		branchBox.setVisible(false);
		branchBox.managedProperty().bind(branchBox.visibleProperty());

		Label rollLbl = new Label("Roll Number");
		rollLbl.getStyleClass().add("apple-field-label");
		final TextField rField = new TextField();
		rField.setPromptText("Numeric Roll No");
		rField.getStyleClass().add("apple-input");
		rField.setPrefHeight(40);
		final VBox rollBox = new VBox(5, rollLbl, rField);
		rollBox.setVisible(false);
		rollBox.managedProperty().bind(rollBox.visibleProperty());

		Label idLbl = new Label("ID No.");
		idLbl.getStyleClass().add("apple-field-label");
		final TextField idField = new TextField();
		idField.setPromptText("Enter ID No.");
		idField.getStyleClass().add("apple-input");
		idField.setPrefHeight(40);
		final VBox idBox = new VBox(5, idLbl, idField);
		idBox.setVisible(false);
		idBox.managedProperty().bind(idBox.visibleProperty());

		final Runnable relayoutSignupGrid = new Runnable() {
			private int lastCols = -1;

			@Override
			public void run() {
				double cw = card.getWidth() > 0 ? card.getWidth() : 560;
				int cols = cw < 460 ? 1 : 2;
				if (cols == lastCols)
					return;
				lastCols = cols;
				grid.getChildren().clear();
				grid.getColumnConstraints().clear();
				for (int c = 0; c < cols; c++) {
					ColumnConstraints cc = new ColumnConstraints();
					cc.setPercentWidth(100.0 / cols);
					grid.getColumnConstraints().add(cc);
				}
				if (cols == 2) {
					grid.add(nameBox, 0, 0);
					grid.add(emailBox, 1, 0);
					grid.add(passBox, 0, 1);
					grid.add(cpassBox, 1, 1);
					grid.add(typeBox, 0, 2);
					grid.add(idBox, 1, 2);
					grid.add(rollBox, 1, 2);
					grid.add(progBox, 0, 3);
					grid.add(branchBox, 1, 3);
				} else {
					grid.add(nameBox, 0, 0);
					grid.add(emailBox, 0, 1);
					grid.add(passBox, 0, 2);
					grid.add(cpassBox, 0, 3);
					grid.add(typeBox, 0, 4);
					grid.add(idBox, 0, 5);
					grid.add(rollBox, 0, 6);
					grid.add(progBox, 0, 7);
					grid.add(branchBox, 0, 8);
				}
			}
		};
		relayoutSignupGrid.run();
		card.widthProperty().addListener(new ChangeListener<Number>() {
			@Override
			public void changed(ObservableValue<? extends Number> obs, Number oldW, Number newW) {
				card.setPadding(newW.doubleValue() < 440 ? new Insets(20, 18, 20, 18) : new Insets(26, 32, 26, 32));
				relayoutSignupGrid.run();
			}
		});

		myComboBox.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				String role = myComboBox.getSelectionModel().getSelectedItem();
				boolean isStudent = "Student".equals(role);
				boolean isStaff = "HOD".equals(role) || "Faculty".equals(role);
				progBox.setVisible(isStudent);
				branchBox.setVisible(isStudent);
				rollBox.setVisible(isStudent);
				idBox.setVisible(isStaff);
			}
		});

		final Label statusBanner = new Label();
		statusBanner.setWrapText(true);
		statusBanner.setMaxWidth(Double.MAX_VALUE);
		statusBanner.setVisible(false);
		statusBanner.managedProperty().bind(statusBanner.visibleProperty());

		final Button signin = new Button("Create Account");
		signin.getStyleClass().add("apple-primary-btn");
		signin.setMaxWidth(Double.MAX_VALUE);
		signin.setPrefHeight(44);
		signin.setDefaultButton(true);
		addButtonPressScale(signin);

		signin.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				name = uField.getText() == null ? "" : uField.getText().trim();
				email_id = eField.getText() == null ? "" : eField.getText().trim();
				password = passField.getText() == null ? "" : passField.getText();
				password1 = cpassField.getText() == null ? "" : cpassField.getText();
				user_type = myComboBox.getSelectionModel().getSelectedItem();

				if (name.isEmpty()) {
					setStatusBanner(statusBanner, "Please enter your full name.", "error");
					uField.requestFocus();
					return;
				}
				if (email_id.isEmpty() || !isValidEmail(email_id)) {
					setStatusBanner(statusBanner, "Please enter a valid email address.", "error");
					eField.requestFocus();
					return;
				}
				if (password.isEmpty()) {
					setStatusBanner(statusBanner, "Please enter a password.", "error");
					passField.requestFocus();
					return;
				}
				if (!password.equals(password1)) {
					setStatusBanner(statusBanner, "Passwords do not match.", "error");
					cpassField.requestFocus();
					return;
				}
				if (user_type == null) {
					setStatusBanner(statusBanner, "Please select an account type.", "error");
					return;
				}
				if ("Student".equals(user_type)) {
					prog = myComboBox1.getSelectionModel().getSelectedItem();
					branch_name = myComboBox2.getSelectionModel().getSelectedItem();
					roll_no = rField.getText() == null ? "" : rField.getText().trim();
					if (roll_no.isEmpty() || !roll_no.matches("\\d+")) {
						setStatusBanner(statusBanner, "Please enter a valid numeric roll number.", "error");
						rField.requestFocus();
						return;
					}
					if (prog == null) {
						setStatusBanner(statusBanner, "Please select your course / program.", "error");
						return;
					}
					if (branch_name == null) {
						setStatusBanner(statusBanner, "Please select your branch.", "error");
						return;
					}
				} else {
					id_no = idField.getText() == null ? "" : idField.getText().trim();
					if (id_no.isEmpty()) {
						setStatusBanner(statusBanner, "Please enter your ID number.", "error");
						idField.requestFocus();
						return;
					}
				}

				try {
					List<Admin> new_adminlist = get_AdminList();
					List<Faculty> new_facultylist = get_FacultyList();
					List<Student> new_studentlist = get_StudentList();
					if (emailExists(email_id, new_adminlist, new_facultylist, new_studentlist)) {
						setStatusBanner(statusBanner, "An account with this email ID already exists.", "error");
						eField.requestFocus();
						return;
					}
					if ("HOD".equals(user_type) || "Admin".equals(user_type)) {
						admin = new Admin();
						admin.set_Profile(name, email_id, password, "HOD", id_no);
						new_adminlist.add(admin);
						serialize_Adminlist(new_adminlist);
						admin.start(primaryStage, new_adminlist);
					} else if ("Faculty".equals(user_type)) {
						faculty = new Faculty();
						faculty.set_Profile(name, email_id, password, user_type, id_no);
						new_facultylist.add(faculty);
						serialize_Facultylist(new_facultylist);
						faculty.start(primaryStage, new_facultylist);
					} else {
						student = new Student();
						student.set_Profile(name, email_id, password, user_type, prog, branch_name, roll_no);
						new_studentlist.add(student);
						serialize_Studentlist(new_studentlist);
						student.start(primaryStage, new_studentlist);
					}
				} catch (Exception e1) {
					e1.printStackTrace();
					setStatusBanner(statusBanner, "Could not create account. Please try again.", "error");
				}
			}
		});

		back.setOnAction(new EventHandler<ActionEvent>() {
			@Override
			public void handle(ActionEvent e) {
				try {
					MainPage(primaryStage);
				} catch (FileNotFoundException e1) {
					e1.printStackTrace();
				}
			}
		});

		card.getChildren().addAll(back, titleBox, grid, statusBanner, signin);
		backdrop.getChildren().add(wrapResponsiveCard(card));

		setAppleScene(primaryStage, backdrop, "Classroom Booking Portal | Create Account");
		animateEntrance(card);
	}

	private boolean emailExists(String email, List<Admin> new_adminlist, List<Faculty> new_facultylist,
			List<Student> new_studentlist) {
		for (Admin ad : new_adminlist) {
			if (ad.getProfile().getemail().equalsIgnoreCase(email))
				return true;
		}
		for (Faculty fac : new_facultylist) {
			if (fac.getProfile().getemail().equalsIgnoreCase(email))
				return true;
		}
		for (Student stu : new_studentlist) {
			if (stu.getProfile().getemail().equalsIgnoreCase(email))
				return true;
		}
		return false;
	}

	/**
	 * Type user.
	 *
	 * @param myComboBox the my combo box
	 */
	private void TypeUser(ComboBox<String> myComboBox) {
		myComboBox.getItems().add("HOD");
		myComboBox.getItems().add("Faculty");
		myComboBox.getItems().add("Student");
	}

	/**
	 * Program.
	 *
	 * @param myComboBox the my combo box
	 */
	private void Program(ComboBox<String> myComboBox) {
		myComboBox.getItems().add("B.Tech");
		myComboBox.getItems().add("M.Tech");
		myComboBox.getItems().add("Ph.D");
		myComboBox.getItems().add("MBA");
		myComboBox.getItems().add("BBA");
		myComboBox.getItems().add("BCA");
		myComboBox.getItems().add("Diploma");
	}

	/**
	 * Branch.
	 *
	 * @param myComboBox the my combo box
	 */
	private void Branch(ComboBox<String> myComboBox) {
		myComboBox.getItems().add("CSE");
		myComboBox.getItems().add("CST");
		myComboBox.getItems().add("IT");
		myComboBox.getItems().add("CSE AI&ML");
		myComboBox.getItems().add("Mechanical");
		myComboBox.getItems().add("Civil");
		myComboBox.getItems().add("ECE");
		myComboBox.getItems().add("EEE");
	}

	/**
	 * Gets the admin list.
	 *
	 * @return the admin list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Admin> get_AdminList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/AdminList"));
			List<Admin> list = new ArrayList<Admin>();
			list = (List<Admin>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Gets the faculty list.
	 *
	 * @return the faculty list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Faculty> get_FacultyList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/FacultyList"));
			List<Faculty> list = new ArrayList<Faculty>();
			list = (List<Faculty>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Gets the student list.
	 *
	 * @return the student list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	public static List<Student> get_StudentList() throws IOException, ClassNotFoundException // deserialize
	{
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/StudentList"));
			List<Student> list = new ArrayList<Student>();
			list = (List<Student>) inFile.readObject();
			return list;
		} finally {
			inFile.close();

		}
	}

	/**
	 * Serialize adminlist.
	 *
	 * @param adminlist the adminlist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Adminlist(List<Admin> adminlist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/AdminList"));
			outFile.writeObject(adminlist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize facultylist.
	 *
	 * @param facultylist the facultylist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Facultylist(List<Faculty> facultylist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/FacultyList"));
			outFile.writeObject(facultylist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Serialize studentlist.
	 *
	 * @param studentlist the studentlist
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize_Studentlist(List<Student> studentlist) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/StudentList"));
			outFile.writeObject(studentlist);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Validate.
	 *
	 * @param email           the email
	 * @param password        the password
	 * @param new_adminlist   the new adminlist
	 * @param new_facultylist the new facultylist
	 * @param new_studentlist the new studentlist
	 * @param cpassField      the cpass field
	 * @param eField          the e field
	 * @param passValidator   the pass validator
	 * @param emailValidator  the email validator
	 * @return true, if successful
	 */
	private boolean validate(String email, String password, List<Admin> new_adminlist, List<Faculty> new_facultylist,
			List<Student> new_studentlist, TextField cpassField, TextField eField, ContextMenu passValidator,
			ContextMenu emailValidator) {
		boolean emailExists = false;
		for (Admin ad : new_adminlist) {
			if (ad.getProfile().getemail().equalsIgnoreCase(email)) {
				emailExists = true;
				break;
			}
		}
		if (!emailExists) {
			for (Faculty fac : new_facultylist) {
				if (fac.getProfile().getemail().equalsIgnoreCase(email)) {
					emailExists = true;
					break;
				}
			}
		}
		if (!emailExists) {
			for (Student stu : new_studentlist) {
				if (stu.getProfile().getemail().equalsIgnoreCase(email)) {
					emailExists = true;
					break;
				}
			}
		}
		if (emailExists) {
			showIconValidator(emailValidator, eField, "./Images/warn.png", "Email ID already exists", "white",
					Side.BOTTOM, 5, 0);
			return true;
		}
		return false;
	}
}

class Room implements Serializable {
	private static final long serialVersionUID = 3741969103847238979L;

	/** The time slot. */
	private String time_slot, room_allotted, audience, course_name, date, user, bookingId, ownerEmail; // course_name also servers purpose

	public String getBookingId() {
		return bookingId;
	}

	public void setBookingId(String bookingId) {
		this.bookingId = bookingId;
	}

	public String getOwnerEmail() {
		return ownerEmail;
	}

	public void setOwnerEmail(String ownerEmail) {
		this.ownerEmail = ownerEmail;
	}

	/** The capacity. */
	private int capacity = 300, day;

	/**
	 * Sets the day.
	 *
	 * @param d the new day
	 */
	public void setday(int d) {
		day = d;
	}

	/**
	 * Sets the time.
	 *
	 * @param time the new time
	 */
	public void settime(String time) {
		time_slot = time;
	}

	/**
	 * Sets the room.
	 *
	 * @param room the new room
	 */
	public void setroom(String room) {
		room_allotted = room;
	}

	/**
	 * Sets the audience.
	 *
	 * @param target the new audience
	 */
	public void setaudience(String target) {
		audience = target;
	}

	/**
	 * Sets the course.
	 *
	 * @param course the new course
	 */
	public void setcourse(String course) {
		course_name = course;
	}

	/**
	 * Sets the capacity.
	 *
	 * @param cap the new capacity
	 */
	public void setcapacity(int cap) {
		capacity = cap;
	}

	/**
	 * Sets the date.
	 *
	 * @param d the new date
	 */
	public void setdate(String d) {
		date = d;
	}

	/**
	 * Sets the user.
	 *
	 * @param u the new user
	 */
	public void setuser(String u) {
		user = u;
	}

	/**
	 * Gets the course.
	 *
	 * @return the course
	 */
	public String getcourse() {
		return course_name;
	}

	/**
	 * Gets the day.
	 *
	 * @return the day
	 */
	public int getDay() {
		return day;
	}

	/**
	 * Gets the time.
	 *
	 * @return the time
	 */
	public String gettime() {
		return time_slot;
	}

	/**
	 * Gets the room.
	 *
	 * @return the room
	 */
	public String getRoom() {
		return room_allotted;
	}

	/**
	 * Gets the audience.
	 *
	 * @return the audience
	 */
	public String getAudience() {
		return audience;
	}

	/**
	 * Gets the date.
	 *
	 * @return the date
	 */
	public String getdate() {
		return date;
	}

	/**
	 * Gets the user.
	 *
	 * @return the user
	 */
	public String getUser() {
		return user;
	}

	/**
	 * Display.
	 */
	public void display() {
		System.out.println(course_name + " " + day + " " + time_slot + " " + room_allotted + " " + audience + " "
				+ capacity + " " + date + " " + user);
	}
}

/**
 * The Class Course.
 */
class Course implements Serializable {
	private static final long serialVersionUID = 6828134853271880118L;

	/** The course name. */
	private String course_name, code, instructor, acronym, course_type;

	/** The credits. */
	private int credits;

	/** The pc. */
	private List<String> pc;

	/** The room. */
	private List<Room> room;

	/**
	 * Instantiates a new course.
	 */
	Course() {
		pc = new ArrayList<String>();
		room = new ArrayList<Room>();
	}

	/**
	 * Sets the course.
	 *
	 * @param course the new course
	 */
	public void setcourse(String course) {
		course_name = course;
	}

	/**
	 * Gets the course.
	 *
	 * @return the course
	 */
	public String getcourse() {
		return course_name;
	}

	/**
	 * Sets the code.
	 *
	 * @param c the new code
	 */
	public void setcode(String c) {
		code = c;
	}

	/**
	 * Gets the code.
	 *
	 * @return the code
	 */
	public String getcode() {
		return code;
	}

	/**
	 * Sets the coursetype.
	 *
	 * @param type the new coursetype
	 */
	public void setcoursetype(String type) {
		course_type = type;
	}

	/**
	 * Gets the type.
	 *
	 * @return the type
	 */
	public String gettype() {
		return course_type;
	}

	/**
	 * Sets the instructor.
	 *
	 * @param name the new instructor
	 */
	public void setInstructor(String name) {
		instructor = name;
	}

	/**
	 * Gets the instructor.
	 *
	 * @return the instructor
	 */
	public String getInstructor() {
		return instructor;
	}

	/**
	 * Sets the credits.
	 *
	 * @param cr the new credits
	 */
	public void setcredits(int cr) {
		credits = cr;
	}

	/**
	 * Gets the credits.
	 *
	 * @return the credits
	 */
	public int getcredits() {
		return credits;
	}

	/**
	 * Sets the acronym.
	 *
	 * @param ac the new acronym
	 */
	public void setacronym(String ac) {
		acronym = ac;
	}

	/**
	 * Gets the acronym.
	 *
	 * @return the acronym
	 */
	public String getacronym() {
		return acronym;
	}

	/**
	 * Findroominfo.
	 *
	 * @param rooms the rooms
	 */
	public void findroominfo(List<Room> rooms) {
		for (int i = 0; i < rooms.size(); i++) {
			if (rooms.get(i).getcourse().equals(course_name))
				room.add(rooms.get(i));
		}
		for (int i = 0; i < room.size(); i++) {
			// room.get(i).display();
		}
	}

	/**
	 * Gets the room list.
	 *
	 * @return the room list
	 */
	public List<Room> getRoomList() {
		return room;
	}

	/**
	 * Adds the pc.
	 *
	 * @param post_c the post c
	 */
	public void add_pc(String post_c) {
		pc.add(post_c);
	}

	/**
	 * Gets the pc.
	 *
	 * @return the pc
	 */
	public List<String> getPc() {
		return pc;
	}

	/**
	 * Display.
	 */
	public void display() {
		System.out.println(course_name);
		System.out.println(course_type);
		System.out.println(code);
		System.out.println(credits);
		System.out.println(instructor);
		System.out.println(acronym);
		for (int i = 0; i < room.size(); i++) {
			room.get(i).display();
		}
		for (int i = 0; i < pc.size(); i++) {
			System.out.println(pc.get(i));
		}
	}
}

/**
 * The Class CourseDatabase.
 */
class CourseDatabase implements Serializable {
	private static final long serialVersionUID = -3420504066716744812L;

	/** The course. */
	Course course;

	/** The course list. */
	private List<Course> course_list;

	/**
	 * Instantiates a new course database.
	 */
	CourseDatabase() {
		course_list = new ArrayList<Course>();
	}

	/**
	 * Serialize.
	 *
	 * @param course_list the course list
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public static void serialize(List<Course> course_list) throws IOException {
		ObjectOutputStream outFile = null;
		try {
			outFile = new ObjectOutputStream(new FileOutputStream("./src/Monsoon2017_Course_info"));
			outFile.writeObject(course_list);
		} finally {
			outFile.close();
		}
	}

	/**
	 * Deserialize.
	 *
	 * @return the list
	 * @throws IOException            Signals that an I/O exception has occurred.
	 * @throws ClassNotFoundException the class not found exception
	 */
	@SuppressWarnings("unchecked")
	public static List<Course> deserialize() throws IOException, ClassNotFoundException {
		ObjectInputStream inFile = null;
		try {
			inFile = new ObjectInputStream(new FileInputStream("./src/Monsoon2017_Course_info"));
			List<Course> list = new ArrayList<Course>();
			list = (List<Course>) inFile.readObject();
			return list;
		} finally {
			inFile.close();
		}
	}

	/**
	 * Retrieve course.
	 *
	 * @param rooms the rooms
	 * @throws IOException Signals that an I/O exception has occurred.
	 */
	public void retrieve_course(List<Room> rooms) throws IOException {
		BufferedReader infile = new BufferedReader(new FileReader("./src/Post_Conditions.csv"));
		infile.readLine();
		String nextline = infile.readLine();
		while (nextline != null) {
			course = new Course();
			String[] fields = nextline.split(";");
			fields[0] = fields[0].replace('\"', ' ');
			course.setcode(fields[0].trim());
			course.setcourse(fields[1].trim());
			course.findroominfo(rooms);
			course.setInstructor(fields[2].trim());
			BufferedReader infile1 = new BufferedReader(new FileReader("./src/AP_Project.csv"));
			infile1.readLine();
			infile1.readLine();
			String nextline1 = infile1.readLine();
			while (nextline1 != null) {
				String[] var = nextline1.split(",");
				if (var.length >= 6 && var[1].replace("\"", "").trim().equalsIgnoreCase(fields[1].trim())) {
					var[0] = var[0].replace("\"", "");
					course.setcoursetype(var[0].trim());
					course.setacronym(var[5].trim());
					course.setcredits(Integer.parseInt(var[4].trim()));
					break;
				}
				nextline1 = infile1.readLine();
			}
			for (int i = 3; i < fields.length; i++) {
				fields[i] = fields[i].replace('\"', ' ');
				course.add_pc(fields[i].trim());
			}
			course_list.add(course);
			nextline = infile.readLine();
			infile1.close();
		}
		infile.close();
		serialize(course_list);
	}
}

class BookingRecord implements Serializable {
	private static final long serialVersionUID = 8192047510293847101L;
	String id;
	String ownerEmail;
	String ownerRole;
	String room;
	String purpose;
	String audience;
	String slotDate;
	String timeSlot;
	String status;
	String bookedOnDate;
	String updatedOnDate;
	String displayUser;
}

	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	

	 

	 

	  

	   

	   

	   

	   

	   

	   

	   

	   

	 

	 

	 

	 

	 

	 

	 

	                   
				          

	

	

	

	

	     

	   

	 

	   

	 

	   

	 

	   

	 

	   

	 

	   

	 

	            

	 

	 

	 

	           
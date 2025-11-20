import java.io.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Single-file implementation of City Library Digital Management System
 * Save as LibraryManager.java
 */
public class LibraryManager {

    // File names
    private static final String BOOKS_FILE = "books.txt";
    private static final String MEMBERS_FILE = "members.txt";

    // In-memory collections
    private Map<Integer, Book> books = new HashMap<>();
    private Map<Integer, Member> members = new HashMap<>();
    private Set<String> categories = new TreeSet<>();

    // Scanner for input
    private Scanner sc = new Scanner(System.in);

    // Next IDs
    private int nextBookId = 100;   // default start
    private int nextMemberId = 200; // default start

    // Email validation regex (simple)
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    // -------------------------
    // Book class
    // -------------------------
    static class Book implements Comparable<Book> {
        int bookId;
        String title;
        String author;
        String category;
        boolean isIssued;

        public Book(int bookId, String title, String author, String category, boolean isIssued) {
            this.bookId = bookId;
            this.title = title;
            this.author = author;
            this.category = category;
            this.isIssued = isIssued;
        }

        public void displayBookDetails() {
            System.out.printf("ID: %d | Title: %s | Author: %s | Category: %s | Issued: %s%n",
                    bookId, title, author, category, isIssued ? "Yes" : "No");
        }

        public void markAsIssued() {
            isIssued = true;
        }

        public void markAsReturned() {
            isIssued = false;
        }

        // Comparable by title
        @Override
        public int compareTo(Book o) {
            return this.title.compareToIgnoreCase(o.title);
        }

        // Serialize for text file as CSV (escape commas simply by replacing)
        public String toFileString() {
            return bookId + "|" + escape(title) + "|" + escape(author) + "|" + escape(category) + "|" + isIssued;
        }

        public static Book fromFileString(String line) {
            // Format: id|title|author|category|isIssued
            String[] parts = line.split("\\|", -1);
            if (parts.length < 5) return null;
            int id = Integer.parseInt(parts[0]);
            String title = unescape(parts[1]);
            String author = unescape(parts[2]);
            String category = unescape(parts[3]);
            boolean issued = Boolean.parseBoolean(parts[4]);
            return new Book(id, title, author, category, issued);
        }

        private static String escape(String s) {
            return s.replace("|", " "); // simple escaping
        }

        private static String unescape(String s) {
            return s;
        }
    }

    // -------------------------
    // Member class
    // -------------------------
    static class Member {
        int memberId;
        String name;
        String email;
        List<Integer> issuedBooks; // list of book IDs

        public Member(int memberId, String name, String email, List<Integer> issuedBooks) {
            this.memberId = memberId;
            this.name = name;
            this.email = email;
            this.issuedBooks = issuedBooks == null ? new ArrayList<>() : issuedBooks;
        }

        public void displayMemberDetails() {
            System.out.printf("ID: %d | Name: %s | Email: %s | Issued Books: %s%n",
                    memberId, name, email, issuedBooks.isEmpty() ? "None" : issuedBooks.toString());
        }

        public void addIssuedBook(int bookId) {
            issuedBooks.add(bookId);
        }

        public boolean returnIssuedBook(int bookId) {
            return issuedBooks.remove((Integer) bookId);
        }

        public String toFileString() {
            // Format: id|name|email|bookId,bookId,...
            StringBuilder sb = new StringBuilder();
            sb.append(memberId).append("|").append(escape(name)).append("|").append(escape(email)).append("|");
            for (int i = 0; i < issuedBooks.size(); i++) {
                sb.append(issuedBooks.get(i));
                if (i < issuedBooks.size() - 1) sb.append(",");
            }
            return sb.toString();
        }

        public static Member fromFileString(String line) {
            String[] parts = line.split("\\|", -1);
            if (parts.length < 4) return null;
            int id = Integer.parseInt(parts[0]);
            String name = unescape(parts[1]);
            String email = unescape(parts[2]);
            List<Integer> issued = new ArrayList<>();
            if (!parts[3].trim().isEmpty()) {
                String[] tokens = parts[3].split(",");
                for (String t : tokens) {
                    try {
                        issued.add(Integer.parseInt(t));
                    } catch (NumberFormatException ignored) {}
                }
            }
            return new Member(id, name, email, issued);
        }

        private static String escape(String s) {
            return s.replace("|", " ");
        }

        private static String unescape(String s) {
            return s;
        }
    }

    // -------------------------
    // Constructor: load data
    // -------------------------
    public LibraryManager() {
        loadFromFile();
    }

    // -------------------------
    // Load data from files
    // -------------------------
    public void loadFromFile() {
        loadBooks();
        loadMembers();
        // adjust next IDs
        if (!books.isEmpty()) {
            nextBookId = Collections.max(books.keySet()) + 1;
        }
        if (!members.isEmpty()) {
            nextMemberId = Collections.max(members.keySet()) + 1;
        }
    }

    private void loadBooks() {
        BufferedReader br = null;
        try {
            File f = new File(BOOKS_FILE);
            if (!f.exists()) {
                f.createNewFile();
                return;
            }
            br = new BufferedReader(new FileReader(f));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                Book b = Book.fromFileString(line);
                if (b != null) {
                    books.put(b.bookId, b);
                    categories.add(b.category);
                }
            }
            System.out.println("Loaded " + books.size() + " books from " + BOOKS_FILE + ".");
        } catch (IOException e) {
            System.out.println("Error loading books: " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
    }

    private void loadMembers() {
        BufferedReader br = null;
        try {
            File f = new File(MEMBERS_FILE);
            if (!f.exists()) {
                f.createNewFile();
                return;
            }
            br = new BufferedReader(new FileReader(f));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                Member m = Member.fromFileString(line);
                if (m != null) {
                    members.put(m.memberId, m);
                }
            }
            System.out.println("Loaded " + members.size() + " members from " + MEMBERS_FILE + ".");
        } catch (IOException e) {
            System.out.println("Error loading members: " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
    }

    // -------------------------
    // Save data to files
    // -------------------------
    public void saveToFile() {
        saveBooks();
        saveMembers();
    }

    private void saveBooks() {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(BOOKS_FILE, false));
            for (Book b : books.values()) {
                bw.write(b.toFileString());
                bw.newLine();
            }
            bw.flush();
        } catch (IOException e) {
            System.out.println("Error saving books: " + e.getMessage());
        } finally {
            closeQuietly(bw);
        }
    }

    private void saveMembers() {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(MEMBERS_FILE, false));
            for (Member m : members.values()) {
                bw.write(m.toFileString());
                bw.newLine();
            }
            bw.flush();
        } catch (IOException e) {
            System.out.println("Error saving members: " + e.getMessage());
        } finally {
            closeQuietly(bw);
        }
    }

    // -------------------------
    // Utility: close quietly
    // -------------------------
    private void closeQuietly(Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (IOException ignored) {}
    }

    // -------------------------
    // Add Book
    // -------------------------
    public void addBook() {
        System.out.println("=== Add Book ===");
        sc.nextLine(); // consume newline
        try {
            System.out.print("Enter Book Title: ");
            String title = sc.nextLine().trim();
            System.out.print("Enter Author: ");
            String author = sc.nextLine().trim();
            System.out.print("Enter Category: ");
            String category = sc.nextLine().trim();

            int id = nextBookId++;
            Book b = new Book(id, title, author, category, false);
            books.put(id, b);
            categories.add(category);

            saveBooks(); // persist
            System.out.println("Book added successfully with ID: " + id);

        } catch (Exception e) {
            System.out.println("Error adding book: " + e.getMessage());
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Add Member
    // -------------------------
    public void addMember() {
        System.out.println("=== Add Member ===");
        sc.nextLine(); // consume newline
        try {
            System.out.print("Enter Member Name: ");
            String name = sc.nextLine().trim();
            System.out.print("Enter Email: ");
            String email = sc.nextLine().trim();

            if (!isValidEmail(email)) {
                System.out.println("Invalid email format. Member not added.");
                return;
            }

            int id = nextMemberId++;
            Member m = new Member(id, name, email, new ArrayList<>());
            members.put(id, m);

            saveMembers(); // persist
            System.out.println("Member added successfully with ID: " + id);

        } catch (Exception e) {
            System.out.println("Error adding member: " + e.getMessage());
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    private boolean isValidEmail(String email) {
        return EMAIL_PATTERN.matcher(email).matches();
    }

    // -------------------------
    // Issue Book
    // -------------------------
    public void issueBook() {
        System.out.println("=== Issue Book ===");
        try {
            System.out.print("Enter Book ID to issue: ");
            int bookId = sc.nextInt();
            System.out.print("Enter Member ID: ");
            int memberId = sc.nextInt();

            Book b = books.get(bookId);
            Member m = members.get(memberId);

            if (b == null) {
                System.out.println("Book ID not found.");
                return;
            }
            if (m == null) {
                System.out.println("Member ID not found.");
                return;
            }
            if (b.isIssued) {
                System.out.println("Book is already issued.");
                return;
            }

            b.markAsIssued();
            m.addIssuedBook(bookId);

            saveBooks();
            saveMembers();
            System.out.println("Book issued successfully.");

        } catch (InputMismatchException e) {
            System.out.println("Invalid input. Please enter numeric IDs.");
            sc.nextLine();
        } catch (Exception e) {
            System.out.println("Error issuing book: " + e.getMessage());
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Return Book
    // -------------------------
    public void returnBook() {
        System.out.println("=== Return Book ===");
        try {
            System.out.print("Enter Book ID to return: ");
            int bookId = sc.nextInt();
            System.out.print("Enter Member ID: ");
            int memberId = sc.nextInt();

            Book b = books.get(bookId);
            Member m = members.get(memberId);

            if (b == null) {
                System.out.println("Book ID not found.");
                return;
            }
            if (m == null) {
                System.out.println("Member ID not found.");
                return;
            }
            if (!b.isIssued) {
                System.out.println("This book is not currently issued.");
                return;
            }

            boolean removed = m.returnIssuedBook(bookId);
            if (!removed) {
                System.out.println("Member does not have this book recorded as issued.");
                // still mark returned to keep system consistent? We'll not return in that case.
                return;
            }

            b.markAsReturned();
            saveBooks();
            saveMembers();
            System.out.println("Book returned successfully.");

        } catch (InputMismatchException e) {
            System.out.println("Invalid input. Please enter numeric IDs.");
            sc.nextLine();
        } catch (Exception e) {
            System.out.println("Error returning book: " + e.getMessage());
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Search Books
    // -------------------------
    public void searchBooks() {
        System.out.println("=== Search Books ===");
        sc.nextLine(); // consume newline
        try {
            System.out.println("Search by: 1) Title 2) Author 3) Category");
            System.out.print("Enter choice: ");
            int choice = Integer.parseInt(sc.nextLine().trim());
            System.out.print("Enter search term: ");
            String term = sc.nextLine().trim().toLowerCase();

            List<Book> results = new ArrayList<>();
            for (Book b : books.values()) {
                switch (choice) {
                    case 1:
                        if (b.title.toLowerCase().contains(term)) results.add(b);
                        break;
                    case 2:
                        if (b.author.toLowerCase().contains(term)) results.add(b);
                        break;
                    case 3:
                        if (b.category.toLowerCase().contains(term)) results.add(b);
                        break;
                    default:
                        System.out.println("Invalid choice.");
                        return;
                }
            }

            if (results.isEmpty()) {
                System.out.println("No books found.");
            } else {
                System.out.println("Found " + results.size() + " book(s):");
                for (Book b : results) b.displayBookDetails();
            }

        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        } catch (Exception e) {
            System.out.println("Error during search: " + e.getMessage());
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Sort Books
    // -------------------------
    public void sortBooks() {
        System.out.println("=== Sort Books ===");
        sc.nextLine(); // consume newline
        try {
            System.out.println("Sort by: 1) Title (default) 2) Author 3) Category");
            System.out.print("Enter choice: ");
            int choice = Integer.parseInt(sc.nextLine().trim());

            List<Book> list = new ArrayList<>(books.values());
            switch (choice) {
                case 1:
                    Collections.sort(list); // Comparable by title
                    break;
                case 2:
                    Collections.sort(list, Comparator.comparing(b -> b.author.toLowerCase()));
                    break;
                case 3:
                    Collections.sort(list, Comparator.comparing(b -> b.category.toLowerCase()));
                    break;
                default:
                    System.out.println("Invalid choice.");
                    return;
            }

            System.out.println("Sorted books:");
            for (Book b : list) b.displayBookDetails();

        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        } catch (Exception e) {
            System.out.println("Error during sorting: " + e.getMessage());
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Display Member Details
    // -------------------------
    public void showMemberDetails() {
        System.out.println("=== Show Member Details ===");
        try {
            System.out.print("Enter Member ID: ");
            int memberId = sc.nextInt();
            Member m = members.get(memberId);
            if (m == null) {
                System.out.println("Member not found.");
                return;
            }
            m.displayMemberDetails();
            // show detailed issued book info
            if (!m.issuedBooks.isEmpty()) {
                System.out.println("Issued book details:");
                for (int id : m.issuedBooks) {
                    Book b = books.get(id);
                    if (b != null) b.displayBookDetails();
                }
            }

        } catch (InputMismatchException e) {
            System.out.println("Invalid input.");
            sc.nextLine();
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Display Book Details
    // -------------------------
    public void showBookDetails() {
        System.out.println("=== Show Book Details ===");
        try {
            System.out.print("Enter Book ID: ");
            int bookId = sc.nextInt();
            Book b = books.get(bookId);
            if (b == null) {
                System.out.println("Book not found.");
                return;
            }
            b.displayBookDetails();

        } catch (InputMismatchException e) {
            System.out.println("Invalid input.");
            sc.nextLine();
        } finally {
            System.out.println("Returning to main menu...");
        }
    }

    // -------------------------
    // Utility: list categories
    // -------------------------
    public void listCategories() {
        System.out.println("=== Categories ===");
        if (categories.isEmpty()) {
            System.out.println("No categories yet.");
        } else {
            for (String c : categories) System.out.println("- " + c);
        }
        System.out.println("Returning to main menu...");
    }

    // -------------------------
    // Main menu loop
    // -------------------------
    public void mainMenu() {
        while (true) {
            System.out.println("\n=== City Library Digital Management System ===");
            System.out.println("1. Add Book");
            System.out.println("2. Add Member");
            System.out.println("3. Issue Book");
            System.out.println("4. Return Book");
            System.out.println("5. Search Books");
            System.out.println("6. Sort Books");
            System.out.println("7. Show Book Details");
            System.out.println("8. Show Member Details");
            System.out.println("9. List Categories");
            System.out.println("10. Save & Exit");
            System.out.print("Enter your choice: ");

            try {
                int choice = sc.nextInt();
                switch (choice) {
                    case 1: addBook(); break;
                    case 2: addMember(); break;
                    case 3: issueBook(); break;
                    case 4: returnBook(); break;
                    case 5: searchBooks(); break;
                    case 6: sortBooks(); break;
                    case 7: showBookDetails(); break;
                    case 8: showMemberDetails(); break;
                    case 9: listCategories(); break;
                    case 10:
                        System.out.println("Saving data and exiting...");
                        saveToFile();
                        System.out.println("Goodbye!");
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Please enter a valid integer choice.");
                sc.nextLine(); // clear
            } catch (Exception e) {
                System.out.println("An error occurred: " + e.getMessage());
                sc.nextLine();
            }
        }
    }

    // -------------------------
    // Main
    // -------------------------
    public static void main(String[] args) {
        LibraryManager lm = new LibraryManager();
        lm.mainMenu();
    }
}

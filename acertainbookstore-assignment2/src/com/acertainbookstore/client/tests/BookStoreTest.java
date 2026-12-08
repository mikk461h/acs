package com.acertainbookstore.client.tests;

import static org.junit.Assert.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.*;

import com.acertainbookstore.business.Book;
import com.acertainbookstore.business.BookCopy;
import com.acertainbookstore.business.BookEditorPick;
import com.acertainbookstore.business.SingleLockConcurrentCertainBookStore;
import com.acertainbookstore.business.ImmutableStockBook;
import com.acertainbookstore.business.StockBook;
import com.acertainbookstore.business.TwoLevelLockingConcurrentCertainBookStore;
import com.acertainbookstore.client.BookStoreHTTPProxy;
import com.acertainbookstore.client.StockManagerHTTPProxy;
import com.acertainbookstore.interfaces.BookStore;
import com.acertainbookstore.interfaces.StockManager;
import com.acertainbookstore.utils.BookStoreConstants;
import com.acertainbookstore.utils.BookStoreException;

/**
 * {@link BookStoreTest} tests the {@link BookStore} interface.
 * 
 * @see BookStore
 */
public class BookStoreTest {

	/** The Constant TEST_ISBN. */
	private static final int TEST_ISBN = 3044560;

	/** The Constant NUM_COPIES. */
	private static final int NUM_COPIES = 5;

	/** The local test. */
	private static boolean localTest = true;

	/** Single lock test */
	private static boolean singleLock = true;

	
	/** The store manager. */
	private static StockManager storeManager;

	/** The client. */
	private static BookStore client;

	/**
	 * Sets the up before class.
	 */
	@BeforeClass
	public static void setUpBeforeClass() {
		try {
			String localTestProperty = System.getProperty(BookStoreConstants.PROPERTY_KEY_LOCAL_TEST);
			localTest = (localTestProperty != null) ? Boolean.parseBoolean(localTestProperty) : localTest;
			
			String singleLockProperty = System.getProperty(BookStoreConstants.PROPERTY_KEY_SINGLE_LOCK);
			singleLock = (singleLockProperty != null) ? Boolean.parseBoolean(singleLockProperty) : singleLock;

			if (localTest) {
				if (singleLock) {
					SingleLockConcurrentCertainBookStore store = new SingleLockConcurrentCertainBookStore();
					storeManager = store;
					client = store;
				} else {
					TwoLevelLockingConcurrentCertainBookStore store = new TwoLevelLockingConcurrentCertainBookStore();
					storeManager = store;
					client = store;
				}
			} else {
				storeManager = new StockManagerHTTPProxy("http://localhost:8081/stock");
				client = new BookStoreHTTPProxy("http://localhost:8081");
			}

			storeManager.removeAllBooks();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * Helper method to add some books.
	 *
	 * @param isbn
	 *            the isbn
	 * @param copies
	 *            the copies
	 * @throws BookStoreException
	 *             the book store exception
	 */
	public void addBooks(int isbn, int copies) throws BookStoreException {
		Set<StockBook> booksToAdd = new HashSet<StockBook>();
		StockBook book = new ImmutableStockBook(isbn, "Test of Thrones", "George RR Testin'", (float) 10, copies, 0, 0,
				0, false);
		booksToAdd.add(book);
		storeManager.addBooks(booksToAdd);
	}

	/**
	 * Helper method to get the default book used by initializeBooks.
	 *
	 * @return the default book
	 */
	public StockBook getDefaultBook() {
		return new ImmutableStockBook(TEST_ISBN, "Harry Potter and JUnit", "JK Unit", (float) 10, NUM_COPIES, 0, 0, 0,
				false);
	}

	/**
	 * Method to add a book, executed before every test case is run.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Before
	public void initializeBooks() throws BookStoreException {
		Set<StockBook> booksToAdd = new HashSet<StockBook>();
		booksToAdd.add(getDefaultBook());
		storeManager.addBooks(booksToAdd);
	}

	/**
	 * Method to clean up the book store, execute after every test case is run.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@After
	public void cleanupBooks() throws BookStoreException {
		storeManager.removeAllBooks();
	}

	/**
	 * Tests basic buyBook() functionality.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testBuyAllCopiesDefaultBook() throws BookStoreException {
		// Set of books to buy
		Set<BookCopy> booksToBuy = new HashSet<BookCopy>();
		booksToBuy.add(new BookCopy(TEST_ISBN, NUM_COPIES));

		// Try to buy books
		client.buyBooks(booksToBuy);

		List<StockBook> listBooks = storeManager.getBooks();
		assertTrue(listBooks.size() == 1);
		StockBook bookInList = listBooks.get(0);
		StockBook addedBook = getDefaultBook();

		assertTrue(bookInList.getISBN() == addedBook.getISBN() && bookInList.getTitle().equals(addedBook.getTitle())
				&& bookInList.getAuthor().equals(addedBook.getAuthor()) && bookInList.getPrice() == addedBook.getPrice()
				&& bookInList.getNumSaleMisses() == addedBook.getNumSaleMisses()
				&& bookInList.getAverageRating() == addedBook.getAverageRating()
				&& bookInList.getNumTimesRated() == addedBook.getNumTimesRated()
				&& bookInList.getTotalRating() == addedBook.getTotalRating()
				&& bookInList.isEditorPick() == addedBook.isEditorPick());
	}

	/**
	 * Tests that books with invalid ISBNs cannot be bought.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testBuyInvalidISBN() throws BookStoreException {
		List<StockBook> booksInStorePreTest = storeManager.getBooks();

		// Try to buy a book with invalid ISBN.
		HashSet<BookCopy> booksToBuy = new HashSet<BookCopy>();
		booksToBuy.add(new BookCopy(TEST_ISBN, 1)); // valid
		booksToBuy.add(new BookCopy(-1, 1)); // invalid

		// Try to buy the books.
		try {
			client.buyBooks(booksToBuy);
			fail();
		} catch (BookStoreException ex) {
			;
		}

		List<StockBook> booksInStorePostTest = storeManager.getBooks();

		// Check pre and post state are same.
		assertTrue(booksInStorePreTest.containsAll(booksInStorePostTest)
				&& booksInStorePreTest.size() == booksInStorePostTest.size());
	}

	/**
	 * Tests that books can only be bought if they are in the book store.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testBuyNonExistingISBN() throws BookStoreException {
		List<StockBook> booksInStorePreTest = storeManager.getBooks();

		// Try to buy a book with ISBN which does not exist.
		HashSet<BookCopy> booksToBuy = new HashSet<BookCopy>();
		booksToBuy.add(new BookCopy(TEST_ISBN, 1)); // valid
		booksToBuy.add(new BookCopy(100000, 10)); // invalid

		// Try to buy the books.
		try {
			client.buyBooks(booksToBuy);
			fail();
		} catch (BookStoreException ex) {
			;
		}

		List<StockBook> booksInStorePostTest = storeManager.getBooks();

		// Check pre and post state are same.
		assertTrue(booksInStorePreTest.containsAll(booksInStorePostTest)
				&& booksInStorePreTest.size() == booksInStorePostTest.size());
	}

	/**
	 * Tests that you can't buy more books than there are copies.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testBuyTooManyBooks() throws BookStoreException {
		List<StockBook> booksInStorePreTest = storeManager.getBooks();

		// Try to buy more copies than there are in store.
		HashSet<BookCopy> booksToBuy = new HashSet<BookCopy>();
		booksToBuy.add(new BookCopy(TEST_ISBN, NUM_COPIES + 1));

		try {
			client.buyBooks(booksToBuy);
			fail();
		} catch (BookStoreException ex) {
			;
		}

		List<StockBook> booksInStorePostTest = storeManager.getBooks();
		assertTrue(booksInStorePreTest.containsAll(booksInStorePostTest)
				&& booksInStorePreTest.size() == booksInStorePostTest.size());
	}

	/**
	 * Tests that you can't buy a negative number of books.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testBuyNegativeNumberOfBookCopies() throws BookStoreException {
		List<StockBook> booksInStorePreTest = storeManager.getBooks();

		// Try to buy a negative number of copies.
		HashSet<BookCopy> booksToBuy = new HashSet<BookCopy>();
		booksToBuy.add(new BookCopy(TEST_ISBN, -1));

		try {
			client.buyBooks(booksToBuy);
			fail();
		} catch (BookStoreException ex) {
			;
		}

		List<StockBook> booksInStorePostTest = storeManager.getBooks();
		assertTrue(booksInStorePreTest.containsAll(booksInStorePostTest)
				&& booksInStorePreTest.size() == booksInStorePostTest.size());
	}

	/**
	 * Tests that all books can be retrieved.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testGetBooks() throws BookStoreException {
		Set<StockBook> booksAdded = new HashSet<StockBook>();
		booksAdded.add(getDefaultBook());

		Set<StockBook> booksToAdd = new HashSet<StockBook>();
		booksToAdd.add(new ImmutableStockBook(TEST_ISBN + 1, "The Art of Computer Programming", "Donald Knuth",
				(float) 300, NUM_COPIES, 0, 0, 0, false));
		booksToAdd.add(new ImmutableStockBook(TEST_ISBN + 2, "The C Programming Language",
				"Dennis Ritchie and Brian Kerninghan", (float) 50, NUM_COPIES, 0, 0, 0, false));

		booksAdded.addAll(booksToAdd);

		storeManager.addBooks(booksToAdd);

		// Get books in store.
		List<StockBook> listBooks = storeManager.getBooks();

		// Make sure the lists equal each other.
		assertTrue(listBooks.containsAll(booksAdded) && listBooks.size() == booksAdded.size());
	}

	/**
	 * Tests that a list of books with a certain feature can be retrieved.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testGetCertainBooks() throws BookStoreException {
		Set<StockBook> booksToAdd = new HashSet<StockBook>();
		booksToAdd.add(new ImmutableStockBook(TEST_ISBN + 1, "The Art of Computer Programming", "Donald Knuth",
				(float) 300, NUM_COPIES, 0, 0, 0, false));
		booksToAdd.add(new ImmutableStockBook(TEST_ISBN + 2, "The C Programming Language",
				"Dennis Ritchie and Brian Kerninghan", (float) 50, NUM_COPIES, 0, 0, 0, false));

		storeManager.addBooks(booksToAdd);

		// Get a list of ISBNs to retrieved.
		Set<Integer> isbnList = new HashSet<Integer>();
		isbnList.add(TEST_ISBN + 1);
		isbnList.add(TEST_ISBN + 2);

		// Get books with that ISBN.
		List<Book> books = client.getBooks(isbnList);

		// Make sure the lists equal each other
		assertTrue(books.containsAll(booksToAdd) && books.size() == booksToAdd.size());
	}

	/**
	 * Tests that books cannot be retrieved if ISBN is invalid.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@Test
	public void testGetInvalidIsbn() throws BookStoreException {
		List<StockBook> booksInStorePreTest = storeManager.getBooks();

		// Make an invalid ISBN.
		HashSet<Integer> isbnList = new HashSet<Integer>();
		isbnList.add(TEST_ISBN); // valid
		isbnList.add(-1); // invalid

		HashSet<BookCopy> booksToBuy = new HashSet<BookCopy>();
		booksToBuy.add(new BookCopy(TEST_ISBN, -1));

		try {
			client.getBooks(isbnList);
			fail();
		} catch (BookStoreException ex) {
			;
		}

		List<StockBook> booksInStorePostTest = storeManager.getBooks();
		assertTrue(booksInStorePreTest.containsAll(booksInStorePostTest)
				&& booksInStorePreTest.size() == booksInStorePostTest.size());
	}


    @Test
    public void testConcurrentBuyAndAddCopies() throws Exception {
        final int NUM_OPERATIONS = 10000;

        Set<BookCopy> booksToAdd1 = new HashSet<>();
        
        booksToAdd1.add(new BookCopy(TEST_ISBN, NUM_OPERATIONS - NUM_COPIES));
        storeManager.addCopies(booksToAdd1);




        // C1: Buys one copy per operation.
        Thread c1 = new Thread(() -> {
            try {

                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    Set<BookCopy> booksToBuy2 = new HashSet<>();
                    booksToBuy2.add(new BookCopy(TEST_ISBN, 1));

                    client.buyBooks(booksToBuy2);
                }
            } catch (Exception e) {
            }
        });

        // C2: Adds one copy per operation.
        Thread c2 = new Thread(() -> {
            try {

                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    Set<BookCopy> booksToAdd = new HashSet<>();
                    booksToAdd.add(new BookCopy(TEST_ISBN, 1));
                    storeManager.addCopies(booksToAdd);
                }
            } catch (Exception e) {
            }
        });

        c1.start();
        c2.start();


        // Wait for both clients to finish.
        c1.join();
        c2.join();


        // Verify that the final stock matches the initial stock.
        List<StockBook> books = storeManager.getBooks();

        assertEquals(1, books.size());
        assertEquals(NUM_OPERATIONS, books.get(0).getNumCopies());
    }

    @Test
    public void testConcurrentBuyAndAddCopiesTogetherWithGetBooks() throws Exception {
        final int NUM_OPERATIONS = 10000;
        storeManager.removeAllBooks();
        Set<BookCopy> booksToAdd1 = new HashSet<>();
        addBooks(1,NUM_OPERATIONS);
        addBooks(2,NUM_OPERATIONS);
        addBooks(3,NUM_OPERATIONS);
        addBooks(4,NUM_OPERATIONS);
        addBooks(5,NUM_OPERATIONS);
        storeManager.addCopies(booksToAdd1);




        // C1: Buys one copy per operation.
        Thread c1 = new Thread(() -> {
            try {
                
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    Set<BookCopy> booksToBuy2 = new HashSet<>();
                    booksToBuy2.add(new BookCopy(1, 1));
                    booksToBuy2.add(new BookCopy(2, 1));
                    booksToBuy2.add(new BookCopy(3, 1));
                    booksToBuy2.add(new BookCopy(4, 1));
                    booksToBuy2.add(new BookCopy(5, 1));

                    client.buyBooks(booksToBuy2);
                    storeManager.addCopies(booksToBuy2);
                }
                

            } catch (Exception e) {
                throw new AssertionError("Thread 1 failed");
            }
        });
		boolean[] failed = { false };
        // C2: Adds one copy per operation.
        Thread c2 = new Thread(() -> {
            try {
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    List<StockBook> books = storeManager.getBooks();


                    if (!(books.get(0).getNumCopies() == books.get(1).getNumCopies()
                        && books.get(1).getNumCopies() == books.get(2).getNumCopies()
                        && books.get(2).getNumCopies() == books.get(3).getNumCopies()
                        && books.get(3).getNumCopies() == books.get(4).getNumCopies())) {
						failed[0] = true;
                    }
                }
            } catch (Exception e) {
                
            }
        });

        c1.start();
        c2.start();


        // Wait for both clients to finish.
        c1.join();
        c2.join();
        assertEquals(false,failed[0]);
    }

    @Test
    public void testConcurrentBuyWithAddCopiesWithGetBooksByISBN() throws Exception {
        final int NUM_OPERATIONS = 10000;
        storeManager.removeAllBooks();
        Set<BookCopy> booksToAdd1 = new HashSet<>();
        addBooks(1,NUM_OPERATIONS);
        addBooks(2,NUM_OPERATIONS);
        addBooks(3,NUM_OPERATIONS);
        addBooks(4,NUM_OPERATIONS);
        addBooks(5,NUM_OPERATIONS);
        storeManager.addCopies(booksToAdd1);




        // C1: Buys one copy per operation.
        Thread c11 = new Thread(() -> {
            try {
                
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    Set<BookCopy> booksToBuy2 = new HashSet<>();
                    booksToBuy2.add(new BookCopy(1, 1));
                    booksToBuy2.add(new BookCopy(2, 1));
                    booksToBuy2.add(new BookCopy(3, 1));
                    booksToBuy2.add(new BookCopy(4, 1));
                    booksToBuy2.add(new BookCopy(5, 1));

                    client.buyBooks(booksToBuy2);
                }
                

            } catch (Exception e) {
                throw new AssertionError("Thread 1 failed");
            }
        });
        // C1: Buys one copy per operation.
        Thread c12 = new Thread(() -> {
            try {
                
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    Set<BookCopy> booksToBuy3 = new HashSet<>();
                    booksToBuy3.add(new BookCopy(1, 1));
                    booksToBuy3.add(new BookCopy(2, 1));
                    booksToBuy3.add(new BookCopy(3, 1));
                    booksToBuy3.add(new BookCopy(4, 1));
                    booksToBuy3.add(new BookCopy(5, 1));

                    storeManager.addCopies(booksToBuy3);
                }
                

            } catch (Exception e) {
                throw new AssertionError("Thread 1 failed");
            }
        });
		boolean[] failed = { false };
        // C2: Adds one copy per operation.
        Thread c2 = new Thread(() -> {
            try {
                for (int i = 0; i < NUM_OPERATIONS; i++) {

                    Set<Integer> booksToBuy4 = new HashSet<>();
                    booksToBuy4.add(1);
                    booksToBuy4.add(2);
                    booksToBuy4.add(3);
                    booksToBuy4.add(4);
                    booksToBuy4.add(5);


                    List<StockBook> books = storeManager.getBooksByISBN(booksToBuy4);


                    if (!(books.get(0).getNumCopies() == books.get(1).getNumCopies()
                            && books.get(1).getNumCopies() == books.get(2).getNumCopies()
                            && books.get(2).getNumCopies() == books.get(3).getNumCopies()
                            && books.get(3).getNumCopies() == books.get(4).getNumCopies())) {
                            failed[0] = true;
                    }
                }
                
            } catch (Exception e) {
                
            }
        });

        c11.start();
        c12.start();
        c2.start();


        // Wait for both clients to finish.
        c11.join();
        c12.join();
        c2.join();
        assertEquals(false,failed[0]);
    }

    @Test
    public void testConcurrentEditorpicks() throws Exception {
        final int NUM_OPERATIONS = 10000;
        storeManager.removeAllBooks();
        Set<BookCopy> booksToAdd1 = new HashSet<>();
        addBooks(1,NUM_OPERATIONS);
        addBooks(2,NUM_OPERATIONS);
        addBooks(3,NUM_OPERATIONS);
        addBooks(4,NUM_OPERATIONS);
        storeManager.addCopies(booksToAdd1);

        Set<BookEditorPick> booksToEditorpicks1 = new HashSet<>();
        booksToEditorpicks1.add(new BookEditorPick(1,true));
        booksToEditorpicks1.add(new BookEditorPick(2,true));
        booksToEditorpicks1.add(new BookEditorPick(3,false));
        booksToEditorpicks1.add(new BookEditorPick(4,false));
        storeManager.updateEditorPicks(booksToEditorpicks1);

        Set<BookEditorPick> booksToEditorpicks2 = new HashSet<>();
        booksToEditorpicks2.add(new BookEditorPick(1,false));
        booksToEditorpicks2.add(new BookEditorPick(2,false));
        booksToEditorpicks2.add(new BookEditorPick(3,true));
        booksToEditorpicks2.add(new BookEditorPick(4,true));



        // C1: Buys one copy per operation.
        Thread c11 = new Thread(() -> {
            try {
                
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    storeManager.updateEditorPicks(booksToEditorpicks1);

                }
                

            } catch (Exception e) {
                throw new AssertionError("Thread 1 failed");
            }
        });
        // C1: Buys one copy per operation.
        Thread c12 = new Thread(() -> {
            try {
                
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    storeManager.updateEditorPicks(booksToEditorpicks2);

                }
                

            } catch (Exception e) {
                throw new AssertionError("Thread 1 failed");
            }
        });
		boolean[] failed = { false };
        // C2: Adds one copy per operation.
        Thread c2 = new Thread(() -> {
            try {
                for (int i = 0; i < NUM_OPERATIONS; i++) {
                    List<Book> books = client.getEditorPicks(4);


                    boolean stateA =
                        books.size() == 2 &&
                        books.stream().anyMatch(b -> b.getISBN() == 1) &&
                        books.stream().anyMatch(b -> b.getISBN() == 2);

                    boolean stateB =
                        books.size() == 2 &&
                        books.stream().anyMatch(b -> b.getISBN() == 3) &&
                        books.stream().anyMatch(b -> b.getISBN() == 4);

                    if (!(stateA || stateB)) {
                        failed[0] = true;
                    }
                }
            } catch (Exception e) {
                
            }
        });

        c11.start();
        c12.start();
        c2.start();


        // Wait for both clients to finish.
        c11.join();
        c12.join();
        c2.join();
        assertEquals(false,failed[0]);
    }


	/**
	 * Tear down after class.
	 *
	 * @throws BookStoreException
	 *             the book store exception
	 */
	@AfterClass
	public static void tearDownAfterClass() throws BookStoreException {
		storeManager.removeAllBooks();

		if (!localTest) {
			((BookStoreHTTPProxy) client).stop();
			((StockManagerHTTPProxy) storeManager).stop();
		}
	}
}

/**
 * 
 */
package com.acertainbookstore.client.workloads;

import java.util.Random;
import java.util.concurrent.Callable;

import com.acertainbookstore.utils.BookStoreException;
import java.util.*;
import com.acertainbookstore.business.StockBook;

/**
 * 
 * Worker represents the workload runner which runs the workloads with
 * parameters using WorkloadConfiguration and then reports the results
 * 
 */
public class Worker implements Callable<WorkerRunResult> {
    private WorkloadConfiguration configuration = null;
    private int numSuccessfulFrequentBookStoreInteraction = 0;
    private int numTotalFrequentBookStoreInteraction = 0;

    public Worker(WorkloadConfiguration config) {
	configuration = config;
    }

    /**
     * Run the appropriate interaction while trying to maintain the configured
     * distributions
     * 
     * Updates the counts of total runs and successful runs for customer
     * interaction
     * 
     * @param chooseInteraction
     * @return
     */
    private boolean runInteraction(float chooseInteraction) {
	try {
	    float percentRareStockManagerInteraction = configuration.getPercentRareStockManagerInteraction();
	    float percentFrequentStockManagerInteraction = configuration.getPercentFrequentStockManagerInteraction();

	    if (chooseInteraction < percentRareStockManagerInteraction) {
		runRareStockManagerInteraction();
	    } else if (chooseInteraction < percentRareStockManagerInteraction
		    + percentFrequentStockManagerInteraction) {
		runFrequentStockManagerInteraction();
	    } else {
		numTotalFrequentBookStoreInteraction++;
		runFrequentBookStoreInteraction();
		numSuccessfulFrequentBookStoreInteraction++;
	    }
	} catch (BookStoreException ex) {
	    return false;
	}
	return true;
    }

    /**
     * Run the workloads trying to respect the distributions of the interactions
     * and return result in the end
     */
    public WorkerRunResult call() throws Exception {
	int count = 1;
	long startTimeInNanoSecs = 0;
	long endTimeInNanoSecs = 0;
	int successfulInteractions = 0;
	long timeForRunsInNanoSecs = 0;

	Random rand = new Random();
	float chooseInteraction;

	// Perform the warmup runs
	while (count++ <= configuration.getWarmUpRuns()) {
	    chooseInteraction = rand.nextFloat() * 100f;
	    runInteraction(chooseInteraction);
	}

	count = 1;
	numTotalFrequentBookStoreInteraction = 0;
	numSuccessfulFrequentBookStoreInteraction = 0;

	// Perform the actual runs
	startTimeInNanoSecs = System.nanoTime();
	while (count++ <= configuration.getNumActualRuns()) {
	    chooseInteraction = rand.nextFloat() * 100f;
	    if (runInteraction(chooseInteraction)) {
		successfulInteractions++;
	    }
	}
	endTimeInNanoSecs = System.nanoTime();
	timeForRunsInNanoSecs += (endTimeInNanoSecs - startTimeInNanoSecs);
	return new WorkerRunResult(successfulInteractions, timeForRunsInNanoSecs, configuration.getNumActualRuns(),
		numSuccessfulFrequentBookStoreInteraction, numTotalFrequentBookStoreInteraction);
    }

    /**
     * Runs the new stock acquisition interaction
     * 
     * @throws BookStoreException
     */
    private void runRareStockManagerInteraction() throws BookStoreException {
		List<StockBook> books = configuration.getStockManager().getBooks();
		Set<StockBook> randomBooks = configuration.getBookSetGenerator().nextSetOfStockBooks(10);
		
		Set<Integer> existingISBNs = new HashSet<>();
		
		for (StockBook book : books) {
			existingISBNs.add(book.getISBN());
		}
		
		Set<StockBook> newBooks = new HashSet<>();

		for (StockBook book : randomBooks) {
			if (existingISBNs.add(book.getISBN())) {
				newBooks.add(book);
			}
		}

		configuration.getStockManager().addBooks(newBooks);
	}

    /**
     * Runs the stock replenishment interaction
     * 
     * @throws BookStoreException
     */
    private void runFrequentStockManagerInteraction(int k) throws BookStoreException {
	// TODO: Add code for Stock Replenishment Interaction
		List<StockBook> books = configuration.getStockManager().getBooks();

		books.sort(Comparator.comparingInt(book -> book.getNumCopies()));

		for (int i=0; i<k; i++ ) {
			configuration.getStockManager.addCopies(configuration.getNumAddCopies());
		}

    }

    /**
     * Runs the customer interaction
     * 
     * @throws BookStoreException
     */
    private void runFrequentBookStoreInteraction() throws BookStoreException {
		List<Book> editorPicks = configuration.getBookStore().getEditorPicks(configuration.getNumEditorPicksToGet());

		Set<Integer> editorPicksISBNs = new HashSet<>();

		for (Book book : editorPicks) {
			editorPicksISBNs.add(book.getISBN());
		}

		Set<Integer> randomISBNs = configuration.getBookSetGenerator().sampleFromSetOfISBNs(editorPicksISBNs, getNumBooksToBuy());

		Set<BookCopy> booksToBuy = new HashSet<>();

		for (Integer isbn : randomISBNs) {
			booksToBuy.add(new BookCopy(isbn, configuration.getNumBookCopiesToBuy()));
		}

		configuration.getBookStore().buyBooks(booksToBuy);
	}

}

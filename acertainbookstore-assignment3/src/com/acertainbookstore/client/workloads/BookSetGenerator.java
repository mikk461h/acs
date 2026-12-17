package com.acertainbookstore.client.workloads;

import com.acertainbookstore.business.ImmutableStockBook;
import com.acertainbookstore.business.StockBook;
import java.util.*;

/**
 * Helper class to generate stockbooks and isbns modelled similar to Random
 * class
 */
public class BookSetGenerator {

	public BookSetGenerator() {
		// TODO Auto-generated constructor stub
	}

	/**
	 * Returns num randomly selected isbns from the input set
	 * 
	 * @param num
	 * @return
	 */
	public Set<Integer> sampleFromSetOfISBNs(Set<Integer> isbns, int num) {
        List<Integer> isbnslist = new ArrayList<>(isbns);
		Collections.shuffle(isbnslist);
        Set<Integer> returnSet = new HashSet<>();
        for (int i=0; i<num; i++) {
            returnSet.add(isbnslist.get(i));
        }
        return(returnSet);
	}

	/**
	 * Return num stock books. For now return an ImmutableStockBook
	 * 
	 * @param num
	 * @return
	 */
	public Set<StockBook> nextSetOfStockBooks(int num) {
		Set<StockBook> returnStockBooks = new HashSet<>();
        for (int i=0; i<num; i++) {
            int randomISBN = new Random().nextInt(1000000);
            int randomCopies = new Random().nextInt(10,100);
            StockBook book = new ImmutableStockBook(randomISBN, "Test of Thrones", "George RR Testin'", (float) 10, randomCopies, 0, 0,
				0, false);
            returnStockBooks.add(book);
        }
        return(returnStockBooks);
	}

}

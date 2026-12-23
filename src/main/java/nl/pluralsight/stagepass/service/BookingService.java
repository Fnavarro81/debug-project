package nl.pluralsight.stagepass.service;

import nl.pluralsight.stagepass.exception.InsufficientSeatsException;
import nl.pluralsight.stagepass.model.Booking;
import nl.pluralsight.stagepass.model.Concert;
import nl.pluralsight.stagepass.repository.BookingRepository;
import nl.pluralsight.stagepass.repository.ConcertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ConcertRepository concertRepository;

    public BookingService(BookingRepository bookingRepository, ConcertRepository concertRepository) {
        this.bookingRepository = bookingRepository;
        this.concertRepository = concertRepository;
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    public List<Booking> getBookingsByConcert(Long concertId) {
        return bookingRepository.findByConcertId(concertId);
    }

    @Transactional
    public Booking createBooking(Booking booking) {
        Concert concert = concertRepository.findById(booking.getConcert().getId())
                .orElseThrow(() -> new RuntimeException("Concert not found"));

        int remainingSeats = concert.getAvailableSeats() - booking.getNumberOfTickets();
        concert.setAvailableSeats(remainingSeats);
        concertRepository.save(concert);

        BigDecimal ticketPrice = concert.getTicketPrice();
        BigDecimal numberOfTickets = BigDecimal.valueOf(booking.getNumberOfTickets());
        BigDecimal totalPrice = ticketPrice.multiply(numberOfTickets);
        booking.setTotalPrice(totalPrice);

        // Set booking date and concert reference
        booking.setBookingDate(LocalDate.now());
        booking.setConcert(concert);

        return bookingRepository.save(booking);
    }

    @Transactional
    public boolean cancelBooking(Long id) {
        Optional<Booking> bookingOptional = bookingRepository.findById(id);
        if (bookingOptional.isEmpty()) {
            return false;
        }

        Booking booking = bookingOptional.get();
        Concert concert = booking.getConcert();
        if (concert != null) {
            int restoredSeats = concert.getAvailableSeats() + booking.getNumberOfTickets();
            concert.setAvailableSeats(restoredSeats);
            concertRepository.save(concert);
        }

        bookingRepository.delete(booking);
        return true;
    }

}

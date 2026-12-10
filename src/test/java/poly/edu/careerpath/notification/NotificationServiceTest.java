package poly.edu.careerpath.notification;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import poly.edu.careerpath.entity.Booking;
import poly.edu.careerpath.entity.BookingContact;
import poly.edu.careerpath.entity.NotificationOutbox;
import poly.edu.careerpath.repository.BookingContactRepository;
import poly.edu.careerpath.repository.BookingDetailRepository;
import poly.edu.careerpath.repository.BookingRepository;
import poly.edu.careerpath.repository.NotificationOutboxRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    private final NotificationOutboxRepository outbox = mock(NotificationOutboxRepository.class);
    private final BookingContactRepository contacts = mock(BookingContactRepository.class);
    private final BookingDetailRepository details = mock(BookingDetailRepository.class);
    private final EmailService email = mock(EmailService.class);
    private final ZaloService zalo = mock(ZaloService.class);
    private final NotificationService service =
            new NotificationService(outbox, mock(BookingRepository.class), details, contacts, email, zalo);

    private NotificationOutbox pending(String channel, String destination, String event) {
        Booking booking = new Booking();
        booking.setId(1L);
        BookingContact contact = new BookingContact();
        contact.setFullName("Nguyễn Quang Tú");
        contact.setBooking(booking);
        NotificationOutbox item = new NotificationOutbox();
        item.setBooking(booking);
        item.setChannel(channel);
        item.setEventType(event);
        item.setDestination(destination);
        item.setStatus("PENDING");
        item.setAttempts(0);
        when(outbox.findTop20ByStatusOrderByCreatedAtAsc("PENDING")).thenReturn(List.of(item));
        when(contacts.findById(1L)).thenReturn(Optional.of(contact));
        return item;
    }

    @Test
    void skipsUnconfiguredProvider() {
        var item = pending("ZALO", "0912345678", "CANCELLED");
        service.dispatch();
        assertEquals("SKIPPED", item.getStatus());
        verify(zalo, never()).sendBooking(anyString(), anyString(), anyLong(), anyString(), anyString());
    }

    @Test
    void sendsVietnameseNotification() {
        var item = pending("EMAIL", "student@example.invalid", "BOOKED");
        when(email.isEnabled()).thenReturn(true);
        service.dispatch();
        assertEquals("SENT", item.getStatus());
        verify(email).send(eq("student@example.invalid"), contains("Đặt lịch thành công"),
                contains("Nguyễn Quang Tú"));
    }

    @Test
    void recordsSafeErrorAndStopsAfterThreeFailures() {
        var item = pending("EMAIL", "student@example.invalid", "REMINDER");
        when(email.isEnabled()).thenReturn(true);
        doThrow(new MailSendException("Private provider details")).when(email).send(anyString(), anyString(), anyString());
        service.dispatch();
        assertEquals("PENDING", item.getStatus());
        service.dispatch();
        service.dispatch();
        assertEquals("FAILED", item.getStatus());
        assertEquals(3, item.getAttempts());
        assertEquals("MailSendException", item.getLastError());
    }

    @Test
    void doesNotEnqueueAnExistingBookingEvent() {
        var booking = new Booking();
        booking.setId(1L);
        when(outbox.existsByBooking_IdAndChannelAndEventType(1L, "EMAIL", "BOOKED")).thenReturn(true);
        when(outbox.existsByBooking_IdAndChannelAndEventType(1L, "ZALO", "BOOKED")).thenReturn(true);
        service.enqueue(booking, "student@example.invalid", "0912345678", "BOOKED");
        verify(outbox, never()).save(any());
    }
}

package com.richa.service;


import com.richa.model.Booking;
import com.richa.model.Ticket;

import java.util.List;

public interface TicketService {

    List<Ticket> generateTicketsForBooking(Booking booking);
}


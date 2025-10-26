package com.example.concurrent.infra;


import com.example.concurrent.model.TicketDetails;
import com.example.concurrent.model.TicketSummary;


public class TicketMapper {
public TicketSummary transformToSummary(TicketDetails details) {
return new TicketSummary(details.id(), "summary(" + details.payload() + ")");
}
}
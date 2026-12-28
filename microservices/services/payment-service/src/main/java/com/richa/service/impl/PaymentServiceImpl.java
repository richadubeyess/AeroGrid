package com.richa.service.impl;


import com.razorpay.RazorpayException;
import com.richa.client.UserClient;
import com.richa.enums.PaymentGateway;
import com.richa.enums.PaymentStatus;
import com.richa.event.PaymentEventProducer;
import com.richa.mapper.PaymentMapper;
import com.richa.model.Payment;
import com.richa.payload.dto.PaymentDTO;
import com.richa.payload.dto.UserDTO;
import com.richa.payload.request.PaymentInitiateRequest;
import com.richa.payload.request.PaymentVerifyRequest;
import com.richa.payload.response.PaymentInitiateResponse;
import com.richa.payload.response.PaymentLinkResponse;
import com.richa.repository.PaymentRepository;
import com.richa.service.PaymentService;
import com.richa.service.gateway.RazorpayService;
import lombok.RequiredArgsConstructor;
import org.json.JSONObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {


    private final PaymentRepository paymentRepository;
    private final RazorpayService razorpayService;
    private final PaymentEventProducer paymentEventProducer;
    private final UserClient userClient;

//    @Override
//    public PaymentInitiateResponse initiatePayment(PaymentInitiateRequest request) throws RazorpayException {
//        paymentRepository.findByBookingId(request.getBookingId())
//                .ifPresent(payment -> {
//                    if(payment.getStatus() == PaymentStatus.SUCCESS){
//                            throw new RuntimeException("payment already completed for this booking");
//                    }
//                });
//
//        Payment payment=Payment.builder()
//                .userId(request.getUserId())
//                .bookingId(request.getBookingId())
//                .amount(request.getAmount())
//                .provider(request.getGateway())
//                .status(PaymentStatus.PENDING)
//                .transactionId(generateTransactionId())
//                .build();
//
//        payment=paymentRepository.save(payment);
//
//        PaymentInitiateResponse response=PaymentInitiateResponse.builder()
//                .paymentId(payment.getId())
//                .gateway(request.getGateway())
//                .transactionId(payment.getTransactionId())
//                .amount(request.getAmount())
//                .description(request.getDescription())
//                .success(true)
//                .message("payment initiated successfully")
//                .build();
//
//        if(request.getGateway()== PaymentGateway.RAZORPAY){
////            fetch user details using feign client
//            UserDTO userDTO=userClient.getUserById(request.getUserId());
//
    ////          create razorpay payment link using razorpay service
//            PaymentLinkResponse paymentLinkResponse=razorpayService.createPaymentLink(
//                    userDTO, payment
//            );
//            // set payment link to payment initiate response
//            response.setRazorpayOrderId(paymentLinkResponse.getPayment_link_id());
//            response.setCheckoutUrl(paymentLinkResponse.getPayment_link_url());
//
//
//        }
//        return response;
//    }

    @Override
    public PaymentInitiateResponse initiatePayment(PaymentInitiateRequest request)
            throws RazorpayException {

        Payment payment = paymentRepository.findByBookingId(request.getBookingId())
                .orElseGet(() -> Payment.builder()
                        .userId(request.getUserId())
                        .bookingId(request.getBookingId())
                        .amount(request.getAmount())
                        .provider(request.getGateway())
                        .status(PaymentStatus.PENDING)
                        .transactionId(generateTransactionId())
                        .build());

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new RuntimeException(
                    "Payment already completed for this booking"
            );
        }

        // Reuse existing pending payment instead of creating duplicates
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setProvider(request.getGateway());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setFailureReason(null);

        payment = paymentRepository.save(payment);

        PaymentInitiateResponse response = PaymentInitiateResponse.builder()
                .paymentId(payment.getId())
                .gateway(request.getGateway())
                .transactionId(payment.getTransactionId())
                .amount(request.getAmount())
                .description(request.getDescription())
                .success(true)
                .message("payment initiated successfully")
                .build();

        if (request.getGateway() == PaymentGateway.RAZORPAY) {

            UserDTO userDTO = userClient.getUserById(request.getUserId());

            PaymentLinkResponse paymentLinkResponse =
                    razorpayService.createPaymentLink(userDTO, payment);

            response.setRazorpayOrderId(
                    paymentLinkResponse.getPayment_link_id()
            );

            response.setCheckoutUrl(
                    paymentLinkResponse.getPayment_link_url()
            );
        }

        return response;
    }

    private String generateTransactionId() {
        return "TXN_"+System.currentTimeMillis()+"_"+
                UUID.randomUUID().toString().substring(0,8).toUpperCase();
    }

    @Override
    public PaymentDTO verifyPayment(PaymentVerifyRequest request) throws Exception {

        JSONObject paymentDetails=razorpayService.fetchPaymentDetails(
                request.getRazorpayPaymentId()
        );

        String status=paymentDetails.optString("status");

        JSONObject notes=paymentDetails.getJSONObject("notes");
        Long paymentId=Long.parseLong(notes.optString("payment_id"));

        Payment payment=paymentRepository.findById(paymentId).orElseThrow(
                () -> new Exception("payment not found")
        );

        boolean isValid="captured".equalsIgnoreCase(status);
        if(isValid){
            if(payment.getProvider()==PaymentGateway.RAZORPAY){
                payment.setProviderPaymentId(request.getRazorpayPaymentId());
            }
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now());
            paymentRepository.save(payment);


//          publish payment success kafka event

            paymentEventProducer.sendPaymentCompleted(payment);

        }else{
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Payment verification failed");
            paymentRepository.save(payment);

//          publish payment failed kafka event
            paymentEventProducer.sendPaymentFailed(payment);
        }
        return PaymentMapper.toDTO(payment);
    }

    @Override
    public Page<PaymentDTO> getAllPayments(Pageable pageable) {
        return paymentRepository.findAll(pageable).map(
                PaymentMapper::toDTO
        );
    }

    @Override
    public Map<Long, PaymentDTO> getPaymentsByBookingIds(List<Long> bookingIds) {
        return paymentRepository.findByBookingIdIn(bookingIds)
                .stream().collect(Collectors.toMap(Payment::getId, PaymentMapper::toDTO));
    }
}

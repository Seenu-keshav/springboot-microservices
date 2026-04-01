package com.ecommerce.payment.service;

import org.springframework.stereotype.Service;

import com.ecommerce.payment.DTO.GatewayOrderResponse;
import com.ecommerce.payment.DTO.PaymentResponse;
import com.ecommerce.payment.DTO.PaymentStatusUpdateRequest;
import com.ecommerce.payment.DTO.RequestPayment;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.enums.PaymentStatus;
import com.ecommerce.payment.exception.PaymentNotFoundException;
import com.ecommerce.payment.repository.PaymentRepository;
import com.ecommerce.payment.util.TransactionGenerator;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl  implements PaymentService{
	private final PaymentRepository paymentRepo;
    private final PaymentGateway paymentGateway; // 👈 ADD THIS

    @Override
    public PaymentResponse createPayment(RequestPayment request) {

        // 1. Create Razorpay Order
        GatewayOrderResponse gatewayOrder =
                paymentGateway.createOrder(
                        request.getOrderId(),
                        request.getAmount()
                );

        // 2. Save payment in DB
        Payment payment = Payment.builder()
                .orderId(request.getOrderId())
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.PENDING)
                .transactionId(gatewayOrder.getGatewayOrderId()) // VERY IMPORTANT
                .build();

        Payment savedPayment = paymentRepo.save(payment);

        // 3. Return response
        return mapToResponse(savedPayment);
    }


	@Override
	public PaymentResponse getPaymentByOrderId(String orderId) {
		Payment payment = paymentRepo.findByOrderId(orderId).orElseThrow(()-> new PaymentNotFoundException("Payment not found for this orderid "+orderId));
		return mapToResponse(payment);
	}

	@Override
	public PaymentResponse updatePaymentStatus(Long PaymentId, PaymentStatusUpdateRequest request) {
		// TODO Auto-generated method stub
		Payment payment = paymentRepo.findById(PaymentId).orElseThrow(()-> new PaymentNotFoundException("payment not found with id "+PaymentId));
		payment.setPaymentStatus(request.getPaymentStatus());
		return mapToResponse(payment);
	}
	private PaymentResponse mapToResponse(Payment payment) {
		return new PaymentResponse(payment.getId(),
				payment.getOrderId(),
				payment.getAmount(),
				payment.getPaymentStatus(),
				payment.getTransactionId());
	}
}

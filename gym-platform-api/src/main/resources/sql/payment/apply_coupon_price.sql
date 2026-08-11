UPDATE payment.customer_order
SET coupon_id = :couponId,
    discount_amount = :discountAmount,
    total_amount = :totalAmount
WHERE id = :orderId
  AND status = 'DRAFT'
  AND coupon_id IS NULL
  AND subtotal_amount = :expectedSubtotal
  AND total_amount = :expectedSubtotal
  AND currency = :currency

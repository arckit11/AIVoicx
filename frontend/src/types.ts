export type OrderStatus = 
  | 'CREATED'
  | 'PAYMENT_PENDING'
  | 'PAYMENT_FAILED'
  | 'CONFIRMED'
  | 'SHIPPED'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'CANCELLED';

export interface StatusEvent {
  status: OrderStatus;
  timestamp: string; // ISO-8601 string
}

export interface FakeOrderModel {
  orderId: string;
  status: OrderStatus;
  estimatedDelivery: string | null;
  createdAt: string;
  lastUpdated: string;
  timeline: StatusEvent[];
}

export interface OverrideResponseModel {
  orderId: string;
  status: OrderStatus;
  message: string;
}

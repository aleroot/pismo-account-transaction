MERGE INTO OPERATION_TYPES(operation_type_id, description)
    KEY(operation_type_id)
    VALUES
    (1, 'PURCHASE'),
    (2, 'INSTALLMENT PURCHASE'),
    (3, 'WITHDRAWAL'),
    (4, 'PAYMENT');
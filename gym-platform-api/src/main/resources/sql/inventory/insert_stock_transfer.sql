INSERT INTO inventory.stock_transfer(
    product_id,
    from_branch_id,
    to_branch_id,
    quantity,
    created_by
)
VALUES (
    :productId,
    :fromBranchId,
    :toBranchId,
    :quantity,
    :createdBy
)
RETURNING id, code

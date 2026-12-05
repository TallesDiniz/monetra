package com.financas.account;

/**
 * Port for querying financial movements (transactions and invoice payments)
 * linked to an account. Extended in Epics E3 and E5 as movement tables are added.
 */
public interface AccountMovementPort {

    long getNetMovementsCents(Long userId, Long accountId);

    boolean hasMovements(Long userId, Long accountId);
}

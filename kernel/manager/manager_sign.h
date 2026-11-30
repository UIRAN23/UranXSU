#ifndef MANAGER_SIGN_H
#define MANAGER_SIGN_H

// UIRAN23/UranXSU
#define EXPECTED_SIZE_URANXSU 0x330
#define EXPECTED_HASH_URANXSU "0d3ebcbfe9cb861e364db09ac471333322f7a4a4a467d8dc2b7eccd7a5f0cc39"

// tiann/KernelSU
#define EXPECTED_SIZE_OFFICIAL 0x033b
#define EXPECTED_HASH_OFFICIAL "c371061b19d8c7d7d6133c6a9bafe198fa944e50c1b31c9d8daa8d7f1fc2d2d6"

// KOWX712/KernelSU
#define EXPECTED_SIZE_KOWX712 0x375
#define EXPECTED_HASH_KOWX712 "484fcba6e6c43b1fb09700633bf2fb4758f13cb0b2f4457b80d075084b26c588"

typedef struct {
    unsigned size;
    const char *sha256;
} apk_sign_key_t;

#endif /* MANAGER_SIGN_H */

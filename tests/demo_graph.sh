#!/bin/sh

demo() {
    echo "\$ ./run.sh $*"
    ./run.sh "$@" 2>&1
    echo "[код завершения: $?]"
    echo
}

demo -t -r tests/data/test_repo.txt -p A
demo -t -r tests/data/test_repo.txt -p D
demo -t -r tests/data/cycle.txt -p A
demo -t -r tests/data/self_loop.txt -p A
demo -t -r tests/data/undeclared.txt -p A
demo -t -r tests/data/complex.txt -p A
demo -t -r tests/data/complex.txt -p E
demo -t -r tests/data/test_repo.txt -p Z
demo -t -r tests/data/invalid.txt -p A

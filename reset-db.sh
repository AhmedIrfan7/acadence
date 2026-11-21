#!/bin/sh
docker start acadence-db > /dev/null
until docker exec acadence-db healthcheck.sh > /dev/null 2>&1; do
    sleep 2
done
docker exec acadence-db sqlplus -s acadence/acadence26@XEPDB1 @/sql/reset.sql

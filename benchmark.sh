wrk -t1 -c1 -d2s --latency \
  -s 'post-widgets.lua' \
  'http://127.0.0.1:9000/widgets' &

wrk -t1 -c1 -d2s --latency \
  -s 'post-widgets.lua' \
  'http://127.0.0.1:9000/widgets' &

wrk -t1 -c1 -d2s --latency \
  -s 'post-widgets.lua' \
  'http://127.0.0.1:9000/widgets' &

wrk -t1 -c1 -d2s --latency \
  -s 'post-widgets.lua' \
  'http://127.0.0.1:9000/widgets' &

wait
import subprocess, threading, queue, time, sys
p=subprocess.Popen(["gradle","runServer","--no-daemon"],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,bufsize=1)
q=queue.Queue()
def read():
    for line in p.stdout:
        print(line,end="",flush=True);q.put(line)
threading.Thread(target=read,daemon=True).start()
deadline=time.monotonic()+240
started=passed=False
try:
    while time.monotonic()<deadline:
        try: line=q.get(timeout=1)
        except queue.Empty:
            if p.poll() is not None:break
            continue
        if not started and 'Done (' in line and 'For help' in line:
            started=True;p.stdin.write("blockdash selftest\n");p.stdin.flush()
        if 'BLOCKDASH_SELFTEST_PASS' in line:
            passed=True;p.stdin.write("stop\n");p.stdin.flush();break
        if 'SELFTEST:' in line and started:break
    if not passed:raise SystemExit("Minecraft collision smoke test failed")
    p.wait(timeout=45)
finally:
    if p.poll() is None:p.terminate()

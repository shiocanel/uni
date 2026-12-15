(defun rest_subarbore (arb nv nm)
  (cond
    ((null arb) nil)
    ((and (> nv 0) (= nv (+ 1 nm))) arb)
    (t (rest_subarbore (cddr arb) (+ nv 1) (+ nm (cadr arb))))
  )
)

(defun cauta_adancime (arb x ad)
  (cond
    ((null arb) nil)
    ((equal (car arb) x) ad)
    ((= (cadr arb) 0) (cauta_adancime (cddr arb) x ad))
    (t (or (cauta_adancime (cddr arb) x (+ ad 1))
           (cauta_adancime (rest_subarbore (cddr arb) 0 0) x ad)))
  )
)

(defun adancime_nod (arb x)
  (cond
    ((null arb) nil)
    ((equal (car arb) x) 0)
    (t (cauta_adancime (cddr arb) x 1))
  )
)
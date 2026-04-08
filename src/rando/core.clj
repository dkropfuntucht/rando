;; - Copyright 2026 - Damon Kropf-Untucht, 2815458 Ontario Inc.
(ns rando.core
  (:require [clojure.tools.cli :as cli]
            [clojure.java.io :as io])
  (:import [java.util Date])
  (:gen-class))

(def exit-code-good          0)
(def exit-code-file-error    1)
(def exit-code-odd           3)

(def history-dir ".rando")
(def history-file ".rando-config")
(def base-config {:max-num nil
                  :history []})

(def cli-options
  [["-u" "--used number" "Mark a number as used"
    :parse-fn #(Integer/parseInt %)
    :validate [#(< 0 % 0x10000) "Must be a number between 0 and 65536"]]
   ["-m" "--max number" "Set the maximum number to generate"
    :parse-fn #(Integer/parseInt %)
    :validate [#(< 0 % 0x10000) "Must be a number between 0 and 65536"]]
   ["-r" "--reset" "Clear the history"]
   ["-p" "--print" "Print the history"]
   ["-h" "--help"]])

(defn write-file!
  [{:keys [:history-dir :history-file :history :exit-code] :as config}]
  (let [the-dir  ^java.io.File history-dir
        the-file ^java.io.File history-file]
    (if (= exit-code exit-code-good)
      (try
        (when-not (.exists the-dir)
          (.mkdirs the-dir))
        (spit the-file
              (-> config
                  (dissoc :exit-code
                          :history-dir
                          :history-file)
                  pr-str))
        (assoc config :exit-code exit-code)
        (catch Throwable t
          (println *err* "Error writing the history file")
          (println *err* t)
          (assoc config :exit-code exit-code-file-error)))
      ;; - exit with the failing code from upstream fn
      config)))

(defn build-config
  [history-dir history-file]
  (let [the-dir  ^java.io.File history-dir
        the-file ^java.io.File history-file]
    (->
     (if (.exists the-file)
       (try
         (-> the-file slurp read-string)
         (catch Throwable t
           (println *err* "Error reading the history file")
           (println *err* t)
           (System/exit 1)))
       base-config)
     (assoc
      :history-dir  the-dir
      :history-file the-file))))

(defn scan-for-yes []
  (let [sb (StringBuilder.)]
    (loop [ch (.read System/in)]
      (if (or (= ch 10) (= ch 13))
        (let [input (.toString sb)]
          (if (= input "yes")
            true
            false))
        (do
          (.append sb (char ch))
          (recur (.read System/in)))))))

(defn reset-history [{:keys [:history-file] :as config}]
  (println "Are you sure?")
  (println "Say \"yes\" to reset history: ")
  (if (scan-for-yes)
    (do (println "Resetting history...")
        (-> config
            (merge base-config)
            (assoc :exit-code exit-code-good)))
    (do
      (println "Aborting reset.")
      (assoc config :exit-code exit-code-good))))

(defn print-history
  [{:keys [:history] :as config}]
  (when (empty? history)
    (println "No history found."))
  (doseq [[date number] history]
    (println (str date ": " number)))
  (assoc config :exit-code exit-code-good))

(defn record-history
  [config number]
  (update-in config [:history] conj [(Date.) number]))

(defn generate-random
  [{:keys [:max-num :history] :as config}]
  (if (nil? max-num)
    (do
      (println "Max number not set. Use --max to set the maximum number to generate.")
      (assoc config :exit-code exit-code-odd))
    (let [used-numbers (set (map second history))
          available    (->> (range 1 (inc max-num))
                            (remove #(contains? used-numbers %))
                            vec)]
      (if (empty? available)
        (do
          (println "No more numbers available to generate.")
          (assoc config :exit-code exit-code-good))
        (let [random-number (rand-nth available)]
          (println "Generated random number:" random-number)
          (-> config
              (record-history random-number)
              (assoc :exit-code exit-code-good)))))))

(defn print-help
  [config {:keys [:summary] :as init-opts}]
  (->> summary
       (str "Generate random numbers with a history of used numbers.\nOptions:\n")
       println)
  (assoc config :exit-code exit-code-good))

(defn print-errors
  [config {:keys [:errors] :as init-opts}]
  (println errors)
  (print-help config init-opts)
  (assoc config :exit-code exit-code-odd))

(defn mark-used
  [number {:keys [:history-file :history] :as config}]
  (-> config
      (record-history number)
      (assoc :exit-code exit-code-good)))

(defn set-max
  [number {:keys [:history-file :history] :as config}]
  (-> config
      (assoc :max-num number)
      (assoc :exit-code exit-code-good)))

(defn -main [& args]
  "The main entry point for the application."
  (let [user-home    (System/getProperty "user.home")
        history-dir' (io/file user-home history-dir)
        history-file (io/file user-home history-dir history-file)
        config       (build-config history-dir' history-file)
        init-opts    (cli/parse-opts args cli-options)
        config'
        (cond
          (some? (:errors init-opts))
          (print-errors config init-opts)

          (get-in init-opts [:options :help] false)
          (print-help config init-opts)

          (get-in init-opts [:options :print] false)
          (print-history config)

          (get-in init-opts [:options :reset] false)
          (write-file! (reset-history config))

          (nat-int? (get-in init-opts [:options :used] nil))
          (write-file!
           (mark-used (get-in init-opts [:options :used]) config))

          (nat-int? (get-in init-opts [:options :max] nil))
          (write-file!
           (set-max (get-in init-opts [:options :max]) config))

          :else
          (write-file! (generate-random config)))]
    (System/exit (:exit-code config'))))
